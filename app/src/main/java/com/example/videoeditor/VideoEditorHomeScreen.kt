package com.example.videoeditor

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.UserWallet
import com.example.model.shouldShowBannerAds
import com.example.ui.components.UnityBannerStrip
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantRose
import com.example.ui.theme.AerovantViolet
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VideoEditorHomeScreen(
    userWallet: UserWallet?,
    hasOwnerMasterAccess: Boolean,
    viewModel: VideoEditorViewModel,
    onUpgradePlan: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val projects by viewModel.projects.collectAsState()
    val recovery by viewModel.recoveryProject.collectAsState()
    val exportHistory by viewModel.exportHistory.collectAsState()

    var inStudio by remember { mutableStateOf(false) }
    var initialStudioTab by remember { mutableStateOf(EditorWorkspaceTab.TIMELINE) }
    var searchQuery by remember { mutableStateOf("") }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.createNewProject("Imported Video Cut")
            viewModel.addImportedUris(uris, TrackType.VIDEO)
            initialStudioTab = EditorWorkspaceTab.TIMELINE
            inStudio = true
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(15)
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.createNewProject("Photo Storyboard")
            viewModel.addImportedUris(uris, TrackType.IMAGE)
            initialStudioTab = EditorWorkspaceTab.TIMELINE
            inStudio = true
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.createNewProject("Music & Voiceover Edit")
            viewModel.addImportedUris(listOf(uri), TrackType.AUDIO)
            initialStudioTab = EditorWorkspaceTab.CREATOR_AUDIO
            inStudio = true
        }
    }

    if (inStudio) {
        VideoEditorStudioScreen(
            userWallet = userWallet,
            hasOwnerMasterAccess = hasOwnerMasterAccess,
            viewModel = viewModel,
            initialTab = initialStudioTab,
            onUpgradePlan = onUpgradePlan,
            onExitStudio = {
                viewModel.saveCurrentProjectAsDraft(isDraft = true)
                inStudio = false
            }
        )
        return
    }

    BackHandler { onBack() }

    val filteredProjects = remember(projects, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) projects else projects.filter { it.title.contains(q, true) }
    }
    val templates = remember { VideoEditorProjectStore.builtInTemplates() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background)
    ) {
        Surface(color = colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("video_editor_home_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Aerovant AI",
                            tint = colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.linearGradient(listOf(AerovantViolet, AerovantCyan))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = "Aerovant Video Editor", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Video Editor Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                        Text("Multi-Track • 2D VFX • Hardware MP4 Export", fontSize = 11.sp, color = AerovantCyan)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (recovery != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AerovantAmber.copy(alpha = 0.14f)),
                        border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.5f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Restore, contentDescription = "Project recovery", tint = AerovantAmber)
                                Spacer(Modifier.width(8.dp))
                                Text("Recover Unsaved Project: ${recovery?.title}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        viewModel.recoverUnsavedProject()
                                        initialStudioTab = EditorWorkspaceTab.TIMELINE
                                        inStudio = true
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AerovantAmber)
                                ) { Text("Recover", color = Color.Black, fontWeight = FontWeight.Bold) }
                                OutlinedButton(
                                    onClick = { viewModel.dismissRecoveryProject() },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) { Text("Dismiss") }
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        viewModel.createNewProject()
                        initialStudioTab = EditorWorkspaceTab.TIMELINE
                        inStudio = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .testTag("video_editor_new_project_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AerovantElectricBlue)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New Project", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    EditorImportTile(
                        icon = Icons.Default.VideoLibrary,
                        label = "Import Video",
                        accent = AerovantCyan,
                        modifier = Modifier.weight(1f),
                        testTag = "video_editor_import_video",
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        }
                    )
                    EditorImportTile(
                        icon = Icons.Default.PhotoLibrary,
                        label = "Import Photos",
                        accent = AerovantViolet,
                        modifier = Modifier.weight(1f),
                        testTag = "video_editor_import_photos",
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    )
                    EditorImportTile(
                        icon = Icons.Default.AudioFile,
                        label = "Import Audio",
                        accent = AerovantEmerald,
                        modifier = Modifier.weight(1f),
                        testTag = "video_editor_import_audio",
                        onClick = { audioPicker.launch(arrayOf("audio/*")) }
                    )
                    EditorImportTile(
                        icon = Icons.Default.AutoAwesome,
                        label = "AI Video Tools",
                        accent = AerovantAmber,
                        modifier = Modifier.weight(1f),
                        testTag = "video_editor_ai_tools_tile",
                        onClick = {
                            viewModel.createNewProject("AI Creator Studio")
                            initialStudioTab = EditorWorkspaceTab.CREATOR_AUDIO
                            inStudio = true
                        }
                    )
                }
            }

            item {
                Text("Quick Templates", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(templates, key = { it.id }) { tpl ->
                        Card(
                            onClick = {
                                viewModel.createProjectFromTemplate(tpl)
                                initialStudioTab = EditorWorkspaceTab.EFFECTS_VFX
                                inStudio = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            border = BorderStroke(1.dp, AerovantViolet.copy(alpha = 0.45f)),
                            modifier = Modifier.width(175.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(tpl.name, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colorScheme.onSurface)
                                Text(tpl.subtitle, fontSize = 11.sp, color = colorScheme.onSurfaceVariant, maxLines = 2)
                                Text(tpl.aspectRatio.label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AerovantCyan)
                            }
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth().testTag("video_editor_search_projects"),
                    placeholder = { Text("Search recent & draft projects...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = AerovantCyan) },
                    trailingIcon = if (searchQuery.isNotBlank()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AerovantCyan,
                        focusedContainerColor = colorScheme.surface,
                        unfocusedContainerColor = colorScheme.surface
                    )
                )
            }

            item {
                Text(
                    text = "Recent & Draft Projects (${filteredProjects.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = colorScheme.onSurface
                )
            }

            if (filteredProjects.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "No saved projects yet. Tap 'New Project' or import videos/photos to start editing.",
                            fontSize = 12.sp,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(filteredProjects, key = { it.id }) { proj ->
                    val dateStr = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(proj.updatedAtMs))
                    Card(
                        onClick = {
                            viewModel.openProject(proj)
                            initialStudioTab = EditorWorkspaceTab.TIMELINE
                            inStudio = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(proj.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${proj.aspectRatio.label} • ${proj.clips.size} clips • ${if (proj.isDraft) "Draft" else "Ready"} • $dateStr",
                                    fontSize = 11.sp,
                                    color = AerovantCyan
                                )
                            }
                            IconButton(onClick = {
                                viewModel.deleteProject(proj.id)
                                Toast.makeText(context, "Project deleted", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete project", tint = AerovantRose)
                            }
                        }
                    }
                }
            }

            if (exportHistory.isNotEmpty()) {
                item {
                    Text("Recent Exports (${exportHistory.size})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = colorScheme.onSurface)
                }
                items(exportHistory.take(5), key = { it.id }) { exp ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        border = BorderStroke(1.dp, AerovantEmerald.copy(alpha = 0.35f))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.projectTitle, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colorScheme.onSurface)
                                Text(
                                    "${exp.resolutionLabel} • ${exp.fps}fps • ${exp.aspectRatioLabel} • ${VideoEditorMediaEngine.formatReadableSize(exp.sizeBytes)}",
                                    fontSize = 11.sp,
                                    color = AerovantEmerald
                                )
                            }
                            Text(
                                text = if (exp.watermarked) "Watermarked" else "Clean",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (exp.watermarked) AerovantAmber else AerovantEmerald
                            )
                        }
                    }
                }
            }
        }

        // Compliant Home-only Banner Ad (never shown inside active editing or export screens)
        if (userWallet.shouldShowBannerAds()) {
            UnityBannerStrip(onRemoveAdsClick = onUpgradePlan)
        }
    }
}

@Composable
private fun EditorImportTile(
    icon: ImageVector,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
