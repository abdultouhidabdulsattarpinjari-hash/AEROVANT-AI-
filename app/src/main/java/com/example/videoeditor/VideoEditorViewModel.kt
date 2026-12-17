package com.example.videoeditor

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AuthRepository
import com.example.data.FirestoreRepository
import com.example.model.AccountApprovalStatus
import com.example.model.SubscriptionTier
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "VideoEditorVM"

sealed class VideoExportUiState {
    data object Idle : VideoExportUiState()
    data class Exporting(val progress: Float, val statusMessage: String) : VideoExportUiState()
    data class Completed(val record: ExportHistoryRecord) : VideoExportUiState()
    data class Failed(val error: String) : VideoExportUiState()
}

class VideoEditorViewModel(
    application: Application,
    private val aiRepo: AiRepository = AiRepository(),
    private val firestoreRepo: FirestoreRepository = FirestoreRepository(application),
    private val authRepo: AuthRepository = AuthRepository()
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        aiRepo = AiRepository(),
        firestoreRepo = FirestoreRepository(application),
        authRepo = AuthRepository()
    )

    private val store by lazy { VideoEditorProjectStore(application) }

    private val _projects = MutableStateFlow<List<VideoProject>>(emptyList())
    val projects: StateFlow<List<VideoProject>> = _projects.asStateFlow()

    private val _recoveryProject = MutableStateFlow<VideoProject?>(null)
    val recoveryProject: StateFlow<VideoProject?> = _recoveryProject.asStateFlow()

    private val _exportHistory = MutableStateFlow<List<ExportHistoryRecord>>(emptyList())
    val exportHistory: StateFlow<List<ExportHistoryRecord>> = _exportHistory.asStateFlow()

    private val _activeProject = MutableStateFlow(VideoProject())
    val activeProject: StateFlow<VideoProject> = _activeProject.asStateFlow()

    private val _selectedClipId = MutableStateFlow<String?>(null)
    val selectedClipId: StateFlow<String?> = _selectedClipId.asStateFlow()

    private val _playheadMs = MutableStateFlow(0L)
    val playheadMs: StateFlow<Long> = _playheadMs.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _timelineZoom = MutableStateFlow(1f)
    val timelineZoom: StateFlow<Float> = _timelineZoom.asStateFlow()

    private val _exportConfig = MutableStateFlow(ExportConfig())
    val exportConfig: StateFlow<ExportConfig> = _exportConfig.asStateFlow()

    private val _exportState = MutableStateFlow<VideoExportUiState>(VideoExportUiState.Idle)
    val exportState: StateFlow<VideoExportUiState> = _exportState.asStateFlow()

    private val _hardwareCap = MutableStateFlow(VideoEditorMediaEngine.probeHardwareCapabilities())
    val hardwareCap: StateFlow<HardwareVideoCapability> = _hardwareCap.asStateFlow()

    private val _aiAssistantOutput = MutableStateFlow("")
    val aiAssistantOutput: StateFlow<String> = _aiAssistantOutput.asStateFlow()

    private val _aiAssistantBusy = MutableStateFlow(false)
    val aiAssistantBusy: StateFlow<Boolean> = _aiAssistantBusy.asStateFlow()

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    private val _canRedo = MutableStateFlow(false)
    val canRedo: StateFlow<Boolean> = _canRedo.asStateFlow()

    private val undoStack = ArrayDeque<VideoProject>()
    private val redoStack = ArrayDeque<VideoProject>()

    private var playbackJob: Job? = null
    private var exportJob: Job? = null

    init {
        refreshStore()
    }

    fun refreshStore() {
        viewModelScope.launch(Dispatchers.IO) {
            _projects.value = store.loadProjects()
            _recoveryProject.value = store.loadAutosaveRecovery()
            _exportHistory.value = store.loadExportHistory()
        }
    }

    fun createNewProject(title: String = "Aerovant Cut #${(_projects.value.size + 1)}"): VideoProject {
        val project = VideoProject(title = title)
        loadProjectIntoEditor(project)
        saveProject(project)
        return project
    }

    fun createProjectFromTemplate(preset: VideoTemplatePreset): VideoProject {
        val project = VideoProject(
            title = preset.starterTitle,
            aspectRatio = preset.aspectRatio,
            activeVfx = preset.vfxPreset,
            activeTransition = preset.transitionPreset
        )
        loadProjectIntoEditor(project)
        saveProject(project)
        return project
    }

    fun openProject(project: VideoProject) {
        loadProjectIntoEditor(project)
    }

    fun recoverUnsavedProject(): VideoProject? {
        val rec = _recoveryProject.value ?: return null
        loadProjectIntoEditor(rec)
        store.clearAutosaveRecovery()
        _recoveryProject.value = null
        return rec
    }

    fun dismissRecoveryProject() {
        store.clearAutosaveRecovery()
        _recoveryProject.value = null
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            store.deleteProject(projectId)
            _projects.value = store.loadProjects()
        }
    }

    fun saveCurrentProjectAsDraft(isDraft: Boolean = true) {
        val updated = _activeProject.value.copy(isDraft = isDraft, updatedAtMs = System.currentTimeMillis())
        _activeProject.value = updated
        saveProject(updated)
        store.clearAutosaveRecovery()
        _recoveryProject.value = null
    }

    private fun saveProject(project: VideoProject) {
        viewModelScope.launch(Dispatchers.IO) {
            store.saveProject(project)
            _projects.value = store.loadProjects()
        }
    }

    private fun loadProjectIntoEditor(project: VideoProject) {
        undoStack.clear()
        redoStack.clear()
        _canUndo.value = false
        _canRedo.value = false
        _activeProject.value = project
        _selectedClipId.value = project.clips.firstOrNull()?.id
        _playheadMs.value = 0L
        _isPlaying.value = false
        _exportConfig.value = _exportConfig.value.copy(aspectRatio = project.aspectRatio)
        _exportState.value = VideoExportUiState.Idle
    }

    private fun commitEdit(transform: (VideoProject) -> VideoProject) {
        val previous = _activeProject.value
        val updated = transform(previous).copy(updatedAtMs = System.currentTimeMillis())
        if (updated == previous) return
        undoStack.addLast(previous)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        _activeProject.value = updated
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = false
        viewModelScope.launch(Dispatchers.IO) {
            store.saveAutosaveRecovery(updated)
        }
    }

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_activeProject.value)
        _activeProject.value = prev
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_activeProject.value)
        _activeProject.value = next
        _canUndo.value = undoStack.isNotEmpty()
        _canRedo.value = redoStack.isNotEmpty()
    }

    fun selectClip(clipId: String?) {
        _selectedClipId.value = clipId
    }

    fun togglePlayback() {
        if (_isPlaying.value) {
            _isPlaying.value = false
            playbackJob?.cancel()
            return
        }
        _isPlaying.value = true
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            while (_isPlaying.value) {
                delay(40L)
                val total = _activeProject.value.totalDurationMs()
                val next = _playheadMs.value + 40L
                _playheadMs.value = if (next >= total) 0L else next
            }
        }
    }

    fun seekTo(ms: Long) {
        val total = _activeProject.value.totalDurationMs()
        _playheadMs.value = ms.coerceIn(0L, total)
    }

    fun stepFrame(forward: Boolean) {
        _isPlaying.value = false
        playbackJob?.cancel()
        val delta = if (forward) 33L else -33L
        seekTo(_playheadMs.value + delta)
    }

    fun setTimelineZoom(zoom: Float) {
        _timelineZoom.value = zoom.coerceIn(0.5f, 3.0f)
    }

    fun toggleSnap() {
        commitEdit { it.copy(snapEnabled = !it.snapEnabled) }
    }

    fun renameProject(title: String) {
        if (title.isBlank()) return
        commitEdit { it.copy(title = title.trim().take(60)) }
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        commitEdit { it.copy(aspectRatio = preset) }
        _exportConfig.value = _exportConfig.value.copy(aspectRatio = preset)
    }

    fun addImportedUris(uris: List<Uri>, trackType: TrackType) {
        if (uris.isEmpty()) return
        commitEdit { p ->
            var cursorMs = p.clips
                .filter { it.trackType == trackType }
                .maxOfOrNull { it.startMs + it.durationMs } ?: 0L
            val newClips = uris.mapIndexed { idx, uri ->
                val clip = TimelineClip(
                    id = "clip_${UUID.randomUUID().toString().take(8)}",
                    title = "${trackType.label} ${p.clips.size + idx + 1}",
                    trackType = trackType,
                    mediaUriString = uri.toString(),
                    startMs = cursorMs,
                    durationMs = 5000L,
                    trimEndMs = 5000L
                )
                cursorMs += 5000L
                clip
            }
            _selectedClipId.value = newClips.firstOrNull()?.id
            p.copy(clips = p.clips + newClips)
        }
    }

    fun addTextLayer(text: String) {
        if (text.isBlank()) return
        val newClip = TimelineClip(
            id = "txt_${UUID.randomUUID().toString().take(8)}",
            title = text.take(24),
            trackType = TrackType.TEXT,
            startMs = _playheadMs.value,
            durationMs = 4500L,
            trimEndMs = 4500L,
            textContent = text.trim()
        )
        commitEdit { it.copy(clips = it.clips + newClip) }
        _selectedClipId.value = newClip.id
    }

    fun addStickerLayer(emoji: String) {
        val newClip = TimelineClip(
            id = "stk_${UUID.randomUUID().toString().take(8)}",
            title = "Sticker $emoji",
            trackType = TrackType.STICKER,
            startMs = _playheadMs.value,
            durationMs = 4000L,
            trimEndMs = 4000L,
            stickerEmoji = emoji
        )
        commitEdit { it.copy(clips = it.clips + newClip) }
        _selectedClipId.value = newClip.id
    }

    fun trimSelectedClip(trimDeltaMs: Long) {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            p.copy(clips = p.clips.map { c ->
                if (c.id == targetId) {
                    val newDur = (c.durationMs + trimDeltaMs).coerceIn(1000L, 60_000L)
                    c.copy(durationMs = newDur, trimEndMs = c.trimStartMs + newDur)
                } else c
            })
        }
    }

    fun splitSelectedClipAtPlayhead() {
        val targetId = _selectedClipId.value ?: return
        val splitPoint = _playheadMs.value
        commitEdit { p ->
            p.copy(clips = TimelineEditingEngine.splitClip(p.clips, targetId, splitPoint))
        }
    }

    fun mergeSelectedWithNext() {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            p.copy(clips = TimelineEditingEngine.mergeWithNext(p.clips, targetId))
        }
    }

    fun duplicateSelectedClip() {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            val src = p.clips.firstOrNull { it.id == targetId } ?: return@commitEdit p
            val dup = src.copy(
                id = "dup_${UUID.randomUUID().toString().take(8)}",
                title = "${src.title} (Copy)",
                startMs = src.startMs + src.durationMs
            )
            _selectedClipId.value = dup.id
            p.copy(clips = p.clips + dup)
        }
    }

    fun deleteSelectedClip() {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            val remaining = p.clips.filterNot { it.id == targetId }
            _selectedClipId.value = remaining.firstOrNull()?.id
            p.copy(clips = remaining)
        }
    }

    fun reorderSelectedClip(moveLater: Boolean) {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            p.copy(clips = TimelineEditingEngine.reorderSameTrack(p.clips, targetId, moveLater))
        }
    }

    fun setSelectedClipSpeed(speed: Float) {
        val targetId = _selectedClipId.value ?: return
        val clamped = speed.coerceIn(0.25f, 4.0f)
        commitEdit { p ->
            p.copy(clips = p.clips.map { if (it.id == targetId) it.copy(speed = clamped) else it })
        }
    }

    fun toggleSelectedReverse() {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            p.copy(clips = p.clips.map { if (it.id == targetId) it.copy(reversed = !it.reversed) else it })
        }
    }

    fun rotateSelectedClip90() {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            p.copy(clips = p.clips.map {
                if (it.id == targetId) it.copy(rotationDeg = (it.rotationDeg + 90) % 360) else it
            })
        }
    }

    fun insertFreezeFrameFromSelected() {
        val targetId = _selectedClipId.value ?: return
        commitEdit { p ->
            val src = p.clips.firstOrNull { it.id == targetId } ?: return@commitEdit p
            val freeze = src.copy(
                id = "frz_${UUID.randomUUID().toString().take(8)}",
                title = "${src.title} (Freeze)",
                trackType = TrackType.IMAGE,
                startMs = _playheadMs.value,
                durationMs = 2000L,
                speed = 1f
            )
            p.copy(clips = p.clips + freeze)
        }
    }

    fun applyVfxPreset(preset: VfxEffectPreset) {
        commitEdit { it.copy(activeVfx = preset) }
    }

    fun applyTransitionPreset(preset: TransitionPreset) {
        commitEdit { it.copy(activeTransition = preset) }
    }

    fun updateColorGrade(transform: (ColorGradeSettings) -> ColorGradeSettings) {
        commitEdit { it.copy(colorGrade = transform(it.colorGrade)) }
    }

    fun updateAudioSettings(transform: (AudioTrackSettings) -> AudioTrackSettings) {
        commitEdit { it.copy(audioSettings = transform(it.audioSettings)) }
    }

    fun addSubtitleCue(text: String) {
        if (text.isBlank()) return
        val start = _playheadMs.value
        val cue = SubtitleCue(startMs = start, endMs = start + 3000L, text = text.trim())
        commitEdit { it.copy(subtitles = (it.subtitles + cue).sortedBy { s -> s.startMs }) }
    }

    fun removeSubtitleCue(id: String) {
        commitEdit { it.copy(subtitles = it.subtitles.filterNot { s -> s.id == id }) }
    }

    fun importSrtText(rawSrt: String): Int {
        val parsed = VideoEditorMediaEngine.parseSrt(rawSrt)
        if (parsed.isNotEmpty()) {
            commitEdit { it.copy(subtitles = parsed) }
        }
        return parsed.size
    }

    fun exportSrtText(): String = VideoEditorMediaEngine.subtitlesToSrt(_activeProject.value.subtitles)

    fun updateExportConfig(
        wallet: UserWallet?,
        hasOwnerMasterAccess: Boolean,
        transform: (ExportConfig) -> ExportConfig,
        onRequiresProForWatermark: () -> Unit
    ) {
        val next = transform(_exportConfig.value)
        if (next.removeWatermarkRequested && !canRemoveWatermark(wallet, hasOwnerMasterAccess)) {
            _exportConfig.value = next.copy(removeWatermarkRequested = false)
            onRequiresProForWatermark()
            return
        }
        _exportConfig.value = next
    }

    fun startExport(
        wallet: UserWallet?,
        hasOwnerMasterAccess: Boolean
    ) {
        val cfg = _exportConfig.value
        val canRemove = canRemoveWatermark(wallet, hasOwnerMasterAccess)
        val applyWatermark = !(cfg.removeWatermarkRequested && canRemove) && !canRemove
        val finalApplyWatermark = if (canRemove && cfg.removeWatermarkRequested) false else !canRemove || !cfg.removeWatermarkRequested

        exportJob?.cancel()
        _exportState.value = VideoExportUiState.Exporting(0.02f, "Starting export...")
        exportJob = viewModelScope.launch {
            val res = VideoEditorMediaEngine.exportProjectMp4(
                context = getApplication(),
                project = _activeProject.value,
                config = cfg,
                applyWatermark = finalApplyWatermark,
                onProgress = { pct, msg ->
                    _exportState.value = VideoExportUiState.Exporting(pct, msg)
                }
            )
            res.onSuccess { record ->
                store.addExportHistoryRecord(record)
                _exportHistory.value = store.loadExportHistory()
                store.clearAutosaveRecovery()
                _recoveryProject.value = null
                _exportState.value = VideoExportUiState.Completed(record)
            }.onFailure { err ->
                if (err is CancellationException) {
                    _exportState.value = VideoExportUiState.Idle
                } else {
                    _exportState.value = VideoExportUiState.Failed(err.message ?: "Export failed on this device encoder.")
                }
            }
        }
    }

    fun cancelExport() {
        exportJob?.cancel()
        _exportState.value = VideoExportUiState.Idle
    }

    fun resetExportState() {
        _exportState.value = VideoExportUiState.Idle
    }

    fun runAiCreatorTool(
        taskPrompt: String,
        userWallet: UserWallet?
    ) {
        val uid = authRepo.currentUser?.uid
        if (uid == null) {
            _aiAssistantOutput.value = "Sign in to use AI Creator Tools (script, SEO hashtags & multilingual captions)."
            return
        }
        if (!UserEntitlementService.canRunProtectedAi(userWallet)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _aiAssistantOutput.value = "Account status ($statusLabel) must be approved before using AI Creator Tools."
            return
        }
        _aiAssistantBusy.value = true
        _aiAssistantOutput.value = ""
        viewModelScope.launch {
            try {
                val p = _activeProject.value
                val fullPrompt = "Video Project Title: ${p.title}\nAspect Ratio: ${p.aspectRatio.label}\nSubtitles: ${p.subtitles.joinToString { it.text }}\nRequest: $taskPrompt"
                var latest = ""
                aiRepo.executeMultimodalToolStream(
                    systemPrompt = "You are a concise, practical YouTube & Reels Video Creator Assistant inside Aerovant AI. Output ready-to-use scripts, SRT cues, hooks, or SEO tags without fluff.",
                    userPrompt = fullPrompt,
                    image = null,
                    modelOverride = "gemini-4-hydrogen",
                    context = getApplication()
                ).collect { chunk ->
                    latest = chunk
                    _aiAssistantOutput.value = chunk
                }
                if (latest.isNotBlank()) {
                    firestoreRepo.deductCredits(uid, "video_creator_ai", 2, "Video Editor AI Assistant")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Creator assistant failed", e)
                _aiAssistantOutput.value = "AI Creator helper failed: ${e.message ?: "Connection error"}"
            } finally {
                _aiAssistantBusy.value = false
            }
        }
    }

    companion object {
        fun canRemoveWatermark(wallet: UserWallet?, hasOwnerMasterAccess: Boolean): Boolean {
            if (hasOwnerMasterAccess || wallet?.isOwner == true) return true
            val tier = SubscriptionTier.fromId(wallet?.planId ?: SubscriptionTier.FREE.id)
            return !tier.hasWatermark
        }
    }
}

object TimelineEditingEngine {
    fun splitClip(clips: List<TimelineClip>, clipId: String, splitAtMs: Long): List<TimelineClip> {
        val idx = clips.indexOfFirst { it.id == clipId }
        if (idx < 0) return clips
        val target = clips[idx]
        val relativeOffset = splitAtMs - target.startMs
        val effectiveSplit = if (relativeOffset in 600L..(target.durationMs - 600L)) {
            relativeOffset
        } else {
            target.durationMs / 2L
        }
        if (target.durationMs < 1200L) return clips

        val firstHalf = target.copy(
            durationMs = effectiveSplit,
            trimEndMs = target.trimStartMs + effectiveSplit
        )
        val secondHalf = target.copy(
            id = "spl_${UUID.randomUUID().toString().take(8)}",
            title = "${target.title} Pt2",
            startMs = target.startMs + effectiveSplit,
            durationMs = target.durationMs - effectiveSplit,
            trimStartMs = target.trimStartMs + effectiveSplit
        )
        return clips.toMutableList().apply {
            removeAt(idx)
            add(idx, firstHalf)
            add(idx + 1, secondHalf)
        }
    }

    fun mergeWithNext(clips: List<TimelineClip>, clipId: String): List<TimelineClip> {
        val target = clips.firstOrNull { it.id == clipId } ?: return clips
        val sameTrack = clips.filter { it.trackType == target.trackType }.sortedBy { it.startMs }
        val pos = sameTrack.indexOfFirst { it.id == clipId }
        if (pos < 0 || pos >= sameTrack.lastIndex) return clips
        val next = sameTrack[pos + 1]
        val merged = target.copy(
            title = "${target.title} + ${next.title}".take(32),
            durationMs = target.durationMs + next.durationMs,
            trimEndMs = target.trimStartMs + target.durationMs + next.durationMs
        )
        return clips.filterNot { it.id == next.id }.map { if (it.id == target.id) merged else it }
    }

    fun reorderSameTrack(clips: List<TimelineClip>, clipId: String, moveLater: Boolean): List<TimelineClip> {
        val target = clips.firstOrNull { it.id == clipId } ?: return clips
        val sameTrack = clips.filter { it.trackType == target.trackType }.sortedBy { it.startMs }.toMutableList()
        val idx = sameTrack.indexOfFirst { it.id == clipId }
        val swapIdx = if (moveLater) idx + 1 else idx - 1
        if (idx < 0 || swapIdx !in sameTrack.indices) return clips

        val a = sameTrack[idx]
        val b = sameTrack[swapIdx]
        val updatedA = a.copy(startMs = b.startMs)
        val updatedB = b.copy(startMs = a.startMs)
        return clips.map {
            when (it.id) {
                a.id -> updatedA
                b.id -> updatedB
                else -> it
            }
        }
    }
}
