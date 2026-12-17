package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.AuthRepository
import com.example.data.FirestoreRepository
import com.example.data.StudentToolRegistry
import com.example.model.AccountApprovalStatus
import com.example.model.StudentHistoryEntry
import com.example.model.StudentPreferences
import com.example.model.StudentToolDefinition
import com.example.model.StudentToolStatus
import com.example.model.StudyProgressSnapshot
import com.example.model.SubscriptionTier
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import com.example.model.WorkspaceItem
import com.example.util.AmbientTrack
import com.example.util.StudyFeedbackCue
import com.example.util.StudyFeedbackEvent
import com.example.util.StudyMilestone
import com.example.util.StudyMilestoneEvaluator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "StudentZoneVM"

sealed class StudentRunState {
    data object Idle : StudentRunState()
    data class Streaming(val partialText: String) : StudentRunState()
    data class Success(
        val output: String,
        val creditsCharged: Int,
        val language: String,
        val isSavedToWorkspace: Boolean = false
    ) : StudentRunState()
    data class Error(val message: String, val creditsCharged: Int = 0) : StudentRunState()
}

enum class PomodoroPhase(val label: String, val shortLabel: String) {
    FOCUS("Focus Session", "Focus"),
    SHORT_BREAK("Short Break", "Short"),
    LONG_BREAK("Long Break", "Long")
}

data class PomodoroPreset(
    val title: String,
    val focusMinutes: Int,
    val shortBreakMinutes: Int,
    val longBreakMinutes: Int
)

data class PomodoroUiState(
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val remainingSeconds: Int = 25 * 60,
    val totalPhaseSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedFocusSessions: Int = 0,
    val totalFocusedMinutes: Int = 0,
    val focusTaskLabel: String = "",
    val completionEventCount: Int = 0,
    val lastCompletedPhase: PomodoroPhase? = null,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val selectedAmbientTrack: AmbientTrack = AmbientTrack.RAIN,
    val isAmbientPlaying: Boolean = false,
    val ambientVolume: Float = 0.45f,
    val autoPlayAmbientOnFocus: Boolean = true
) {
    val formattedTime: String
        get() {
            val mins = (remainingSeconds.coerceAtLeast(0)) / 60
            val secs = (remainingSeconds.coerceAtLeast(0)) % 60
            return String.format(Locale.US, "%02d:%02d", mins, secs)
        }

    val progress: Float
        get() {
            if (totalPhaseSeconds <= 0) return 0f
            val elapsed = (totalPhaseSeconds - remainingSeconds).coerceIn(0, totalPhaseSeconds)
            return elapsed.toFloat() / totalPhaseSeconds.toFloat()
        }

    fun durationSecondsFor(targetPhase: PomodoroPhase): Int = when (targetPhase) {
        PomodoroPhase.FOCUS -> focusMinutes * 60
        PomodoroPhase.SHORT_BREAK -> shortBreakMinutes * 60
        PomodoroPhase.LONG_BREAK -> longBreakMinutes * 60
    }
}

class StudentZoneViewModel(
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

    private val _history = MutableStateFlow<List<StudentHistoryEntry>>(emptyList())
    val history: StateFlow<List<StudentHistoryEntry>> = _history.asStateFlow()

    private val _preferences = MutableStateFlow(StudentPreferences())
    val preferences: StateFlow<StudentPreferences> = _preferences.asStateFlow()

    private val _studentWorkspaceItems = MutableStateFlow<List<WorkspaceItem>>(emptyList())
    val studentWorkspaceItems: StateFlow<List<WorkspaceItem>> = _studentWorkspaceItems.asStateFlow()

    private val _adminCostOverrides = MutableStateFlow<Map<String, Int>>(emptyMap())
    val adminCostOverrides: StateFlow<Map<String, Int>> = _adminCostOverrides.asStateFlow()

    private val _runState = MutableStateFlow<StudentRunState>(StudentRunState.Idle)
    val runState: StateFlow<StudentRunState> = _runState.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pomodoroState = MutableStateFlow(loadSavedPomodoroState())
    val pomodoroState: StateFlow<PomodoroUiState> = _pomodoroState.asStateFlow()

    private val _studyProgress = MutableStateFlow(loadSavedStudyProgress())
    val studyProgress: StateFlow<StudyProgressSnapshot> = _studyProgress.asStateFlow()

    private val _latestMilestone = MutableStateFlow<StudyMilestone?>(null)
    val latestMilestone: StateFlow<StudyMilestone?> = _latestMilestone.asStateFlow()

    private val _feedbackEvents = MutableSharedFlow<StudyFeedbackEvent>(extraBufferCapacity = 12)
    val feedbackEvents: SharedFlow<StudyFeedbackEvent> = _feedbackEvents.asSharedFlow()

    private val unlockedMilestoneIds = mutableSetOf<String>().apply {
        addAll(loadSavedMilestoneIds())
    }

    private var activeRunJob: Job? = null
    private var pomodoroTickerJob: Job? = null
    private var lastInputSummary: String = ""
    private var lastTool: StudentToolDefinition? = null

    init {
        viewModelScope.launch {
            authRepo.authStateFlow().collect { user ->
                if (user != null) {
                    startObservers(user.uid)
                } else {
                    _history.value = emptyList()
                    _preferences.value = StudentPreferences()
                    _studentWorkspaceItems.value = emptyList()
                    _studyProgress.value = loadSavedStudyProgress()
                }
            }
        }
    }

    private var historyJob: Job? = null
    private var prefsJob: Job? = null
    private var workspaceJob: Job? = null
    private var costsJob: Job? = null
    private var studyProgressJob: Job? = null

    private fun startObservers(uid: String) {
        historyJob?.cancel()
        prefsJob?.cancel()
        workspaceJob?.cancel()
        costsJob?.cancel()
        studyProgressJob?.cancel()

        historyJob = viewModelScope.launch {
            firestoreRepo.observeStudentHistory(uid)
                .catch { e -> Log.w(TAG, "History observe error", e) }
                .collect { _history.value = it }
        }

        prefsJob = viewModelScope.launch {
            firestoreRepo.observeStudentPreferences(uid)
                .catch { e -> Log.w(TAG, "Prefs observe error", e) }
                .collect { _preferences.value = it }
        }

        workspaceJob = viewModelScope.launch {
            firestoreRepo.observeWorkspaceItems(uid)
                .catch { e -> Log.w(TAG, "Workspace observe error", e) }
                .collect { items ->
                    _studentWorkspaceItems.value = items.filter { it.toolId.startsWith("student_") }
                }
        }

        costsJob = viewModelScope.launch {
            firestoreRepo.observeStudentToolCosts()
                .catch { e -> Log.w(TAG, "Admin cost overrides observe error", e) }
                .collect { _adminCostOverrides.value = it }
        }

        studyProgressJob = viewModelScope.launch {
            firestoreRepo.observeStudyProgress(uid)
                .catch { e -> Log.w(TAG, "Study progress observe error", e) }
                .collect { remote ->
                    val merged = if (remote.selectedSubjects.isNotEmpty() || remote.completedTopicsCount > 0) {
                        remote
                    } else {
                        _studyProgress.value.copy(userId = uid)
                    }
                    _studyProgress.value = merged
                    persistLocalStudyProgress(merged)
                }
        }
    }

    fun getEffectiveCreditCost(tool: StudentToolDefinition): Int =
        _adminCostOverrides.value[tool.id] ?: tool.defaultCreditCost

    fun clearRunState() {
        activeRunJob?.cancel()
        _runState.value = StudentRunState.Idle
        _statusBanner.value = null
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun toggleFavoriteTool(toolId: String) {
        val uid = authRepo.currentUser?.uid ?: return
        val current = _preferences.value
        val updatedFavs = if (toolId in current.favoriteToolIds) {
            current.favoriteToolIds - toolId
        } else {
            listOf(toolId) + current.favoriteToolIds
        }
        _preferences.value = current.copy(favoriteToolIds = updatedFavs)
        viewModelScope.launch {
            firestoreRepo.saveStudentPreferences(uid, updatedFavs, current.recentToolIds)
        }
    }

    private fun recordRecentTool(toolId: String) {
        val uid = authRepo.currentUser?.uid ?: return
        val current = _preferences.value
        val updatedRecents = (listOf(toolId) + current.recentToolIds.filterNot { it == toolId }).take(12)
        _preferences.value = current.copy(recentToolIds = updatedRecents)
        viewModelScope.launch {
            firestoreRepo.saveStudentPreferences(uid, current.favoriteToolIds, updatedRecents)
        }
    }

    fun executeStudentTool(
        tool: StudentToolDefinition,
        inputValues: Map<String, String>,
        selectedLanguage: String,
        attachedImage: Bitmap?,
        userWallet: UserWallet?,
        selectedModelId: String = "gemini-4-hydrogen"
    ) {
        val uid = authRepo.currentUser?.uid
        if (uid == null) {
            _runState.value = StudentRunState.Error("Please sign in to run Student Zone AI tools.")
            return
        }

        if (!UserEntitlementService.canRunProtectedAi(userWallet)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _runState.value = StudentRunState.Error(
                "Account access blocked ($statusLabel). Administrator approval is required before using Student Zone AI tools."
            )
            return
        }

        if (tool.status != StudentToolStatus.WORKING) {
            _runState.value = StudentRunState.Error("${tool.name} is currently ${tool.status.displayLabel}. No credits were charged.")
            return
        }

        // Respect subscription permissions
        val tier = SubscriptionTier.fromId(userWallet?.planId ?: SubscriptionTier.FREE.id)
        if (tool.requiresProPlan && !tier.isPro && userWallet?.isOwner != true) {
            _runState.value = StudentRunState.Error("This tool requires a Pro or Advanced plan. Upgrade your plan to unlock it.")
            return
        }

        // Validate inputs (allow image-supported tools to run with a photo even if multiline text is blank)
        val missingField = tool.inputs.firstOrNull { field ->
            field.isRequired &&
                inputValues[field.id].isNullOrBlank() &&
                !(tool.supportsImageInput && attachedImage != null && field.type == com.example.model.InputType.MULTILINE)
        }
        if (missingField != null) {
            _runState.value = StudentRunState.Error("Please fill in '${missingField.label}' before generating.")
            return
        }

        val effectiveCost = getEffectiveCreditCost(tool)
        val balance = userWallet?.creditsBalance ?: 0L
        val hasFreeToolPass = (userWallet?.freeToolPasses ?: 0L) > 0L
        if (userWallet?.isOwner != true && !hasFreeToolPass && balance < effectiveCost) {
            _runState.value = StudentRunState.Error(
                "Insufficient credits (Balance: $balance, Required: $effectiveCost). Watch an ad for extra credits/free passes or upgrade."
            )
            return
        }
        val creditsToShowCharged = if (userWallet?.isOwner == true || hasFreeToolPass) 0 else effectiveCost

        activeRunJob?.cancel()
        lastTool = tool
        lastInputSummary = StudentToolRegistry.buildInputSummary(tool, inputValues, attachedImage != null)

        val systemPrompt = StudentToolRegistry.buildSystemPrompt(tool, selectedLanguage)
        val userPrompt = StudentToolRegistry.buildUserPrompt(tool, inputValues)
        val preferredModel = selectedModelId.trim().ifBlank { "gemini-4-hydrogen" }

        _runState.value = StudentRunState.Streaming("")

        activeRunJob = viewModelScope.launch {
            var latestText = ""
            try {
                aiRepo.executeMultimodalToolStream(
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    image = attachedImage,
                    modelOverride = preferredModel,
                    context = getApplication()
                ).collect { snapshot ->
                    latestText = snapshot
                    _runState.value = StudentRunState.Streaming(snapshot)
                }

                if (latestText.isBlank()) {
                    _runState.value = StudentRunState.Error(
                        "The AI engine returned an empty response. No credits were charged — please retry.",
                        creditsCharged = 0
                    )
                    return@launch
                }

                // Deduct credits ONLY after confirmed successful generation
                val deductRes = firestoreRepo.deductCredits(
                    userId = uid,
                    toolId = tool.id,
                    cost = effectiveCost,
                    toolName = "Student Zone: ${tool.name}"
                )
                if (deductRes.isFailure) {
                    Log.w(TAG, "Credit deduction warning after generation: ${deductRes.exceptionOrNull()?.message}")
                }

                // Record recent tool + user-specific study history + usage telemetry
                recordRecentTool(tool.id)
                firestoreRepo.saveStudentHistory(
                    StudentHistoryEntry(
                        userId = uid,
                        toolId = tool.id,
                        toolName = tool.name,
                        category = tool.category.displayName,
                        language = selectedLanguage,
                        inputSummary = lastInputSummary,
                        output = latestText,
                        creditsUsed = creditsToShowCharged
                    )
                )
                firestoreRepo.logStudentToolUsage(
                    userId = uid,
                    toolId = tool.id,
                    toolName = tool.name,
                    category = tool.category.displayName,
                    creditsUsed = creditsToShowCharged
                )
                incrementCompletedTopics(autoSaveRemote = true)

                _runState.value = StudentRunState.Success(
                    output = latestText,
                    creditsCharged = creditsToShowCharged,
                    language = selectedLanguage,
                    isSavedToWorkspace = false
                )

                val estimatedHistoryCount = (_history.value.size + 1).coerceAtLeast(1)
                val historyMilestone = StudyMilestoneEvaluator.evaluateStudyHistoryMilestone(
                    studyHistoryCount = estimatedHistoryCount,
                    alreadyUnlockedIds = unlockedMilestoneIds
                )
                if (historyMilestone != null) {
                    recordUnlockedMilestone(historyMilestone)
                    _feedbackEvents.tryEmit(
                        StudyFeedbackEvent(
                            cue = StudyFeedbackCue.STUDY_MILESTONE,
                            bannerMessage = "Milestone Unlocked: ${historyMilestone.title} — ${historyMilestone.subtitle}",
                            milestone = historyMilestone
                        )
                    )
                } else {
                    _feedbackEvents.tryEmit(
                        StudyFeedbackEvent(
                            cue = StudyFeedbackCue.TOOL_STUDY_COMPLETE,
                            bannerMessage = "${tool.name} ready!"
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Student tool execution failed (0 credits charged)", e)
                val cleanMessage = e.message?.takeIf { it.isNotBlank() }
                    ?: "Generation failed due to a temporary connection issue."
                _runState.value = StudentRunState.Error(
                    message = "$cleanMessage\n\nNo credits were deducted for this failed attempt.",
                    creditsCharged = 0
                )
            }
        }
    }

    fun saveCurrentResultToWorkspace(userWallet: UserWallet?) {
        val successState = _runState.value as? StudentRunState.Success ?: return
        val tool = lastTool ?: return
        val uid = authRepo.currentUser?.uid ?: return
        val tier = SubscriptionTier.fromId(userWallet?.planId ?: SubscriptionTier.FREE.id)
        val needsWatermarkPass = tier.hasWatermark && userWallet?.isOwner != true

        viewModelScope.launch {
            val cleanExportGranted = if (!needsWatermarkPass) {
                true
            } else {
                firestoreRepo.consumeWatermarkFreePass(uid, "Student Workspace: ${tool.name}")
                    .getOrDefault(false)
            }
            val hasWatermark = !cleanExportGranted

            val item = WorkspaceItem(
                userId = uid,
                toolId = tool.id,
                toolName = tool.name,
                category = "Student Zone • ${tool.category.displayName}",
                title = "${tool.name} (${successState.language})",
                inputSummary = lastInputSummary,
                content = successState.output,
                mediaType = "text",
                hasWatermark = hasWatermark
            )
            val result = firestoreRepo.saveWorkspaceItem(item)
            result.onSuccess {
                _runState.value = successState.copy(isSavedToWorkspace = true)
                _statusBanner.value = if (needsWatermarkPass && cleanExportGranted) {
                    "Saved Watermark-Free using your Ad HD Pass!"
                } else {
                    "Saved to your Student Workspace!"
                }

                val estimatedNoteCount = (_studentWorkspaceItems.value.size + 1).coerceAtLeast(1)
                val noteMilestone = StudyMilestoneEvaluator.evaluateSavedNoteMilestone(
                    savedNoteCount = estimatedNoteCount,
                    alreadyUnlockedIds = unlockedMilestoneIds
                )
                if (noteMilestone != null) {
                    recordUnlockedMilestone(noteMilestone)
                    _feedbackEvents.tryEmit(
                        StudyFeedbackEvent(
                            cue = StudyFeedbackCue.STUDY_MILESTONE,
                            bannerMessage = "Milestone Unlocked: ${noteMilestone.title} — ${noteMilestone.subtitle}",
                            milestone = noteMilestone
                        )
                    )
                } else {
                    _feedbackEvents.tryEmit(
                        StudyFeedbackEvent(
                            cue = StudyFeedbackCue.TIMER_ACTION_TAP,
                            bannerMessage = "Saved to your Student Workspace!"
                        )
                    )
                }
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Could not save note to workspace."
            }
        }
    }

    fun deleteHistoryEntry(entryId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteStudentHistory(entryId)
        }
    }

    fun deleteWorkspaceNote(itemId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteWorkspaceItem(itemId)
        }
    }

    fun updateAdminToolCost(toolId: String, newCost: Int, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            val res = firestoreRepo.updateStudentToolCost(toolId, newCost)
            onResult(res)
        }
    }

    /**
     * Applies AEROVANT's subscription watermark policy to exported study documents.
     * Pro/Advanced/Owner users export clean watermark-free study guides;
     * Free tier exports include the Aerovant Student Zone footer attribution.
     */
    fun formatExportDocument(
        toolName: String,
        category: String,
        language: String,
        content: String,
        userWallet: UserWallet?,
        asMarkdown: Boolean
    ): String {
        val tier = SubscriptionTier.fromId(userWallet?.planId ?: SubscriptionTier.FREE.id)
        val hasAdHdPass = (userWallet?.watermarkFreePasses ?: 0L) > 0L
        val applyWatermark = tier.hasWatermark && userWallet?.isOwner != true && !hasAdHdPass
        val footer = if (applyWatermark) {
            "\n\n---\nGenerated with AEROVANT AI — Student Zone (Free Plan). Upgrade to Pro for clean watermark-free study exports."
        } else {
            ""
        }
        return if (asMarkdown) {
            "# $toolName\n\n> Category: $category | Language: $language\n\n$content$footer"
        } else {
            "$toolName\nCategory: $category | Language: $language\n========================================\n\n$content$footer"
        }
    }

    // ==================== Study Dashboard, Subjects, Reminders & Progress ====================

    private fun loadSavedStudyProgress(): StudyProgressSnapshot {
        return try {
            val prefs = getApplication<Application>().getSharedPreferences(POMODORO_PREFS, Context.MODE_PRIVATE)
            val subjectsRaw = prefs.getString(KEY_STUDY_SUBJECTS, "Mathematics,Science,Computer Science").orEmpty()
            val subjects = subjectsRaw.split(",").map { it.trim() }.filter { it.isNotBlank() }.ifEmpty {
                listOf("Mathematics", "Science")
            }
            StudyProgressSnapshot(
                selectedSubjects = subjects,
                dailyStudyGoalMinutes = prefs.getInt(KEY_STUDY_GOAL_MIN, 90).coerceIn(15, 600),
                reminderEnabled = prefs.getBoolean(KEY_STUDY_REMINDER_ENABLED, false),
                reminderTimeLabel = prefs.getString(KEY_STUDY_REMINDER_TIME, "07:00 PM") ?: "07:00 PM",
                completedTopicsCount = prefs.getInt(KEY_STUDY_COMPLETED_TOPICS, 0).coerceAtLeast(0),
                quizAveragePercent = prefs.getInt(KEY_STUDY_QUIZ_AVG, 0).coerceIn(0, 100),
                activeStudyPlanTitle = prefs.getString(KEY_STUDY_PLAN_TITLE, "").orEmpty(),
                activeStudyPlanSummary = prefs.getString(KEY_STUDY_PLAN_SUMMARY, "").orEmpty()
            )
        } catch (_: Throwable) {
            StudyProgressSnapshot()
        }
    }

    private fun persistLocalStudyProgress(snapshot: StudyProgressSnapshot) {
        try {
            getApplication<Application>().getSharedPreferences(POMODORO_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_STUDY_SUBJECTS, snapshot.selectedSubjects.joinToString(","))
                .putInt(KEY_STUDY_GOAL_MIN, snapshot.dailyStudyGoalMinutes)
                .putBoolean(KEY_STUDY_REMINDER_ENABLED, snapshot.reminderEnabled)
                .putString(KEY_STUDY_REMINDER_TIME, snapshot.reminderTimeLabel)
                .putInt(KEY_STUDY_COMPLETED_TOPICS, snapshot.completedTopicsCount)
                .putInt(KEY_STUDY_QUIZ_AVG, snapshot.quizAveragePercent)
                .putString(KEY_STUDY_PLAN_TITLE, snapshot.activeStudyPlanTitle)
                .putString(KEY_STUDY_PLAN_SUMMARY, snapshot.activeStudyPlanSummary)
                .apply()
        } catch (_: Throwable) {
            // Safe no-op in non-Android unit test contexts
        }
    }

    private fun updateStudyProgress(updated: StudyProgressSnapshot, autoSaveRemote: Boolean = true) {
        _studyProgress.value = updated
        persistLocalStudyProgress(updated)
        if (autoSaveRemote) {
            val uid = authRepo.currentUser?.uid
            if (uid != null) {
                viewModelScope.launch {
                    firestoreRepo.saveStudyProgress(uid, updated)
                }
            }
        }
    }

    fun toggleStudySubject(subject: String) {
        val current = _studyProgress.value
        val next = if (subject in current.selectedSubjects) {
            val removed = current.selectedSubjects - subject
            if (removed.isEmpty()) current.selectedSubjects else removed
        } else {
            (current.selectedSubjects + subject).take(10)
        }
        updateStudyProgress(current.copy(selectedSubjects = next))
    }

    fun updateDailyStudyGoal(minutes: Int) {
        val current = _studyProgress.value
        updateStudyProgress(current.copy(dailyStudyGoalMinutes = minutes.coerceIn(15, 600)))
    }

    fun toggleStudyReminder(enabled: Boolean, timeLabel: String = _studyProgress.value.reminderTimeLabel) {
        val current = _studyProgress.value
        updateStudyProgress(current.copy(reminderEnabled = enabled, reminderTimeLabel = timeLabel))
    }

    fun incrementCompletedTopics(autoSaveRemote: Boolean = true) {
        val current = _studyProgress.value
        updateStudyProgress(
            current.copy(completedTopicsCount = current.completedTopicsCount + 1),
            autoSaveRemote = autoSaveRemote
        )
    }

    fun saveCustomStudyPlanSummary(title: String, summary: String) {
        val current = _studyProgress.value
        updateStudyProgress(
            current.copy(
                activeStudyPlanTitle = title.take(120),
                activeStudyPlanSummary = summary.take(400)
            )
        )
    }

    // ==================== Pomodoro Study Timer & Feedback Engine ====================

    private fun loadSavedPomodoroState(): PomodoroUiState {
        return try {
            val prefs = getApplication<Application>().getSharedPreferences(POMODORO_PREFS, Context.MODE_PRIVATE)
            val focusMin = prefs.getInt(KEY_FOCUS_MINUTES, 25).coerceIn(MIN_FOCUS_MIN, MAX_FOCUS_MIN)
            val shortMin = prefs.getInt(KEY_SHORT_BREAK_MINUTES, 5).coerceIn(MIN_SHORT_BREAK_MIN, MAX_SHORT_BREAK_MIN)
            val longMin = prefs.getInt(KEY_LONG_BREAK_MINUTES, 15).coerceIn(MIN_LONG_BREAK_MIN, MAX_LONG_BREAK_MIN)
            val task = prefs.getString(KEY_FOCUS_TASK, "").orEmpty()
            val completedCount = prefs.getInt(KEY_COMPLETED_SESSIONS, 0).coerceAtLeast(0)
            val totalMinutes = prefs.getInt(KEY_TOTAL_FOCUSED_MINUTES, 0).coerceAtLeast(0)
            val sound = prefs.getBoolean(KEY_SOUND_ENABLED, true)
            val haptics = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
            val ambientTrack = AmbientTrack.fromId(prefs.getString(KEY_AMBIENT_TRACK, AmbientTrack.RAIN.id))
            val ambientVolume = prefs.getFloat(KEY_AMBIENT_VOLUME, 0.45f).coerceIn(0.05f, 1.0f)
            val autoPlayAmbient = prefs.getBoolean(KEY_AUTO_PLAY_AMBIENT, true)
            PomodoroUiState(
                phase = PomodoroPhase.FOCUS,
                focusMinutes = focusMin,
                shortBreakMinutes = shortMin,
                longBreakMinutes = longMin,
                remainingSeconds = focusMin * 60,
                totalPhaseSeconds = focusMin * 60,
                completedFocusSessions = completedCount,
                totalFocusedMinutes = totalMinutes,
                focusTaskLabel = task,
                soundEnabled = sound,
                hapticsEnabled = haptics,
                selectedAmbientTrack = ambientTrack,
                isAmbientPlaying = false,
                ambientVolume = ambientVolume,
                autoPlayAmbientOnFocus = autoPlayAmbient
            )
        } catch (_: Throwable) {
            PomodoroUiState()
        }
    }

    private fun loadSavedMilestoneIds(): Set<String> {
        return try {
            getApplication<Application>()
                .getSharedPreferences(POMODORO_PREFS, Context.MODE_PRIVATE)
                .getStringSet(KEY_UNLOCKED_MILESTONES, emptySet())
                ?: emptySet()
        } catch (_: Throwable) {
            emptySet()
        }
    }

    private fun recordUnlockedMilestone(milestone: StudyMilestone) {
        unlockedMilestoneIds.add(milestone.id)
        _latestMilestone.value = milestone
        try {
            getApplication<Application>()
                .getSharedPreferences(POMODORO_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_UNLOCKED_MILESTONES, unlockedMilestoneIds.toSet())
                .apply()
        } catch (_: Throwable) {
            // Safe no-op in non-Android unit tests
        }
    }

    fun dismissLatestMilestone() {
        _latestMilestone.value = null
    }

    private fun persistPomodoroSettings(state: PomodoroUiState) {
        try {
            getApplication<Application>()
                .getSharedPreferences(POMODORO_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_FOCUS_MINUTES, state.focusMinutes)
                .putInt(KEY_SHORT_BREAK_MINUTES, state.shortBreakMinutes)
                .putInt(KEY_LONG_BREAK_MINUTES, state.longBreakMinutes)
                .putString(KEY_FOCUS_TASK, state.focusTaskLabel)
                .putInt(KEY_COMPLETED_SESSIONS, state.completedFocusSessions)
                .putInt(KEY_TOTAL_FOCUSED_MINUTES, state.totalFocusedMinutes)
                .putBoolean(KEY_SOUND_ENABLED, state.soundEnabled)
                .putBoolean(KEY_HAPTICS_ENABLED, state.hapticsEnabled)
                .putString(KEY_AMBIENT_TRACK, state.selectedAmbientTrack.id)
                .putFloat(KEY_AMBIENT_VOLUME, state.ambientVolume)
                .putBoolean(KEY_AUTO_PLAY_AMBIENT, state.autoPlayAmbientOnFocus)
                .apply()
        } catch (_: Throwable) {
            // Safe no-op in non-Android unit test contexts
        }
    }

    fun selectAmbientTrack(track: AmbientTrack) {
        val current = _pomodoroState.value
        val updated = if (current.selectedAmbientTrack == track) {
            current.copy(isAmbientPlaying = !current.isAmbientPlaying)
        } else {
            current.copy(selectedAmbientTrack = track, isAmbientPlaying = true)
        }
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
    }

    fun toggleAmbientPlayback() {
        val current = _pomodoroState.value
        _pomodoroState.value = current.copy(isAmbientPlaying = !current.isAmbientPlaying)
    }

    fun setAmbientVolume(volume: Float) {
        val updated = _pomodoroState.value.copy(ambientVolume = volume.coerceIn(0.05f, 1.0f))
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
    }

    fun toggleAutoPlayAmbientOnFocus() {
        val updated = _pomodoroState.value.let { it.copy(autoPlayAmbientOnFocus = !it.autoPlayAmbientOnFocus) }
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
    }

    fun togglePomodoroSound() {
        val updated = _pomodoroState.value.let { it.copy(soundEnabled = !it.soundEnabled) }
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
        if (updated.soundEnabled) {
            _feedbackEvents.tryEmit(
                StudyFeedbackEvent(
                    cue = StudyFeedbackCue.TOOL_STUDY_COMPLETE,
                    bannerMessage = "Study chimes enabled"
                )
            )
        }
    }

    fun togglePomodoroHaptics() {
        val updated = _pomodoroState.value.let { it.copy(hapticsEnabled = !it.hapticsEnabled) }
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
        if (updated.hapticsEnabled) {
            _feedbackEvents.tryEmit(
                StudyFeedbackEvent(
                    cue = StudyFeedbackCue.TIMER_ACTION_TAP,
                    bannerMessage = "Haptic feedback enabled"
                )
            )
        }
    }

    fun previewPomodoroFeedback() {
        _feedbackEvents.tryEmit(
            StudyFeedbackEvent(
                cue = StudyFeedbackCue.POMODORO_FOCUS_COMPLETE,
                bannerMessage = "Pomodoro completion chime & haptic preview"
            )
        )
    }

    fun togglePomodoroStartPause() {
        val current = _pomodoroState.value
        if (current.isRunning) {
            pomodoroTickerJob?.cancel()
            _pomodoroState.value = current.copy(
                isRunning = false,
                isAmbientPlaying = if (current.autoPlayAmbientOnFocus) false else current.isAmbientPlaying
            )
        } else {
            val shouldStartAmbient = current.autoPlayAmbientOnFocus && current.phase == PomodoroPhase.FOCUS
            _pomodoroState.value = current.copy(
                isRunning = true,
                isAmbientPlaying = if (shouldStartAmbient) true else current.isAmbientPlaying
            )
            startPomodoroTicker()
        }
        _feedbackEvents.tryEmit(
            StudyFeedbackEvent(
                cue = StudyFeedbackCue.BUTTON_CLICK,
                bannerMessage = ""
            )
        )
    }

    private fun startPomodoroTicker() {
        pomodoroTickerJob?.cancel()
        pomodoroTickerJob = viewModelScope.launch {
            while (isActive && _pomodoroState.value.isRunning) {
                delay(1000L)
                if (_pomodoroState.value.isRunning) {
                    advancePomodoroTick()
                }
            }
        }
    }

    internal fun advancePomodoroTick() {
        val current = _pomodoroState.value
        if (current.remainingSeconds > 1) {
            val nextRemaining = current.remainingSeconds - 1
            _pomodoroState.value = current.copy(remainingSeconds = nextRemaining)
            if (nextRemaining in 1..3) {
                _feedbackEvents.tryEmit(
                    StudyFeedbackEvent(
                        cue = StudyFeedbackCue.TIMER_COUNTDOWN_TICK,
                        bannerMessage = ""
                    )
                )
            }
        } else {
            completeCurrentPomodoroPhase()
        }
    }

    fun skipPomodoroPhase() {
        _feedbackEvents.tryEmit(
            StudyFeedbackEvent(
                cue = StudyFeedbackCue.BUTTON_CLICK,
                bannerMessage = ""
            )
        )
        completeCurrentPomodoroPhase(countAsCompletedFocus = false)
    }

    private fun completeCurrentPomodoroPhase(countAsCompletedFocus: Boolean = true) {
        pomodoroTickerJob?.cancel()
        val current = _pomodoroState.value
        val wasFocus = current.phase == PomodoroPhase.FOCUS
        val newCompletedCount = if (wasFocus && countAsCompletedFocus) {
            current.completedFocusSessions + 1
        } else {
            current.completedFocusSessions
        }
        val newTotalFocused = if (wasFocus && countAsCompletedFocus) {
            current.totalFocusedMinutes + current.focusMinutes
        } else {
            current.totalFocusedMinutes
        }

        val nextPhase = when (current.phase) {
            PomodoroPhase.FOCUS -> {
                if (newCompletedCount > 0 && newCompletedCount % 4 == 0) {
                    PomodoroPhase.LONG_BREAK
                } else {
                    PomodoroPhase.SHORT_BREAK
                }
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
        }
        val nextDuration = current.durationSecondsFor(nextPhase)
        val updated = current.copy(
            phase = nextPhase,
            remainingSeconds = nextDuration,
            totalPhaseSeconds = nextDuration,
            isRunning = false,
            isAmbientPlaying = false,
            completedFocusSessions = newCompletedCount,
            totalFocusedMinutes = newTotalFocused,
            completionEventCount = if (countAsCompletedFocus) current.completionEventCount + 1 else current.completionEventCount,
            lastCompletedPhase = if (countAsCompletedFocus) current.phase else current.lastCompletedPhase
        )
        _pomodoroState.value = updated
        if (countAsCompletedFocus) {
            persistPomodoroSettings(updated)
            val milestone = if (wasFocus) {
                StudyMilestoneEvaluator.evaluatePomodoroMilestones(
                    completedFocusSessions = newCompletedCount,
                    totalFocusedMinutes = newTotalFocused,
                    alreadyUnlockedIds = unlockedMilestoneIds
                )
            } else {
                null
            }
            if (milestone != null) {
                recordUnlockedMilestone(milestone)
                _feedbackEvents.tryEmit(
                    StudyFeedbackEvent(
                        cue = StudyFeedbackCue.STUDY_MILESTONE,
                        bannerMessage = "${milestone.title}: ${milestone.subtitle}",
                        milestone = milestone
                    )
                )
            } else {
                val cue = if (wasFocus) {
                    StudyFeedbackCue.POMODORO_FOCUS_COMPLETE
                } else {
                    StudyFeedbackCue.POMODORO_BREAK_COMPLETE
                }
                val msg = if (wasFocus) {
                    "Focus session complete! Ready for ${nextPhase.label.lowercase()}."
                } else {
                    "Break finished! Ready for your next focus session."
                }
                _feedbackEvents.tryEmit(
                    StudyFeedbackEvent(
                        cue = cue,
                        bannerMessage = msg
                    )
                )
            }
        }
    }

    fun resetPomodoro() {
        pomodoroTickerJob?.cancel()
        val current = _pomodoroState.value
        val duration = current.durationSecondsFor(current.phase)
        _pomodoroState.value = current.copy(
            remainingSeconds = duration,
            totalPhaseSeconds = duration,
            isRunning = false,
            isAmbientPlaying = false
        )
        _feedbackEvents.tryEmit(
            StudyFeedbackEvent(
                cue = StudyFeedbackCue.BUTTON_CLICK,
                bannerMessage = ""
            )
        )
    }

    fun selectPomodoroPhase(phase: PomodoroPhase) {
        pomodoroTickerJob?.cancel()
        val current = _pomodoroState.value
        val duration = current.durationSecondsFor(phase)
        _pomodoroState.value = current.copy(
            phase = phase,
            remainingSeconds = duration,
            totalPhaseSeconds = duration,
            isRunning = false,
            isAmbientPlaying = false
        )
        _feedbackEvents.tryEmit(
            StudyFeedbackEvent(
                cue = StudyFeedbackCue.BUTTON_CLICK,
                bannerMessage = ""
            )
        )
    }

    fun updatePomodoroIntervals(
        focusMinutes: Int = _pomodoroState.value.focusMinutes,
        shortBreakMinutes: Int = _pomodoroState.value.shortBreakMinutes,
        longBreakMinutes: Int = _pomodoroState.value.longBreakMinutes
    ) {
        val current = _pomodoroState.value
        val clampedFocus = focusMinutes.coerceIn(MIN_FOCUS_MIN, MAX_FOCUS_MIN)
        val clampedShort = shortBreakMinutes.coerceIn(MIN_SHORT_BREAK_MIN, MAX_SHORT_BREAK_MIN)
        val clampedLong = longBreakMinutes.coerceIn(MIN_LONG_BREAK_MIN, MAX_LONG_BREAK_MIN)

        val temp = current.copy(
            focusMinutes = clampedFocus,
            shortBreakMinutes = clampedShort,
            longBreakMinutes = clampedLong
        )
        val newDuration = temp.durationSecondsFor(temp.phase)
        val updated = if (!current.isRunning) {
            temp.copy(remainingSeconds = newDuration, totalPhaseSeconds = newDuration)
        } else {
            temp
        }
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
    }

    fun applyPomodoroPreset(preset: PomodoroPreset) {
        pomodoroTickerJob?.cancel()
        val current = _pomodoroState.value
        val temp = current.copy(
            focusMinutes = preset.focusMinutes.coerceIn(MIN_FOCUS_MIN, MAX_FOCUS_MIN),
            shortBreakMinutes = preset.shortBreakMinutes.coerceIn(MIN_SHORT_BREAK_MIN, MAX_SHORT_BREAK_MIN),
            longBreakMinutes = preset.longBreakMinutes.coerceIn(MIN_LONG_BREAK_MIN, MAX_LONG_BREAK_MIN),
            isRunning = false
        )
        val duration = temp.durationSecondsFor(temp.phase)
        val updated = temp.copy(remainingSeconds = duration, totalPhaseSeconds = duration)
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
    }

    fun updateFocusTaskLabel(label: String) {
        val updated = _pomodoroState.value.copy(focusTaskLabel = label.take(80))
        _pomodoroState.value = updated
        persistPomodoroSettings(updated)
    }

    override fun onCleared() {
        pomodoroTickerJob?.cancel()
        super.onCleared()
    }

    companion object {
        private const val POMODORO_PREFS = "aerovant_student_pomodoro_prefs"
        private const val KEY_FOCUS_MINUTES = "focus_minutes"
        private const val KEY_SHORT_BREAK_MINUTES = "short_break_minutes"
        private const val KEY_LONG_BREAK_MINUTES = "long_break_minutes"
        private const val KEY_FOCUS_TASK = "focus_task"
        private const val KEY_COMPLETED_SESSIONS = "completed_focus_sessions"
        private const val KEY_TOTAL_FOCUSED_MINUTES = "total_focused_minutes"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_UNLOCKED_MILESTONES = "unlocked_milestones"
        private const val KEY_AMBIENT_TRACK = "ambient_track"
        private const val KEY_AMBIENT_VOLUME = "ambient_volume"
        private const val KEY_AUTO_PLAY_AMBIENT = "auto_play_ambient_on_focus"
        private const val KEY_STUDY_SUBJECTS = "study_subjects"
        private const val KEY_STUDY_GOAL_MIN = "study_goal_min"
        private const val KEY_STUDY_REMINDER_ENABLED = "study_reminder_enabled"
        private const val KEY_STUDY_REMINDER_TIME = "study_reminder_time"
        private const val KEY_STUDY_COMPLETED_TOPICS = "study_completed_topics"
        private const val KEY_STUDY_QUIZ_AVG = "study_quiz_avg"
        private const val KEY_STUDY_PLAN_TITLE = "study_plan_title"
        private const val KEY_STUDY_PLAN_SUMMARY = "study_plan_summary"

        const val MIN_FOCUS_MIN = 5
        const val MAX_FOCUS_MIN = 90
        const val MIN_SHORT_BREAK_MIN = 1
        const val MAX_SHORT_BREAK_MIN = 30
        const val MIN_LONG_BREAK_MIN = 5
        const val MAX_LONG_BREAK_MIN = 45

        val DEFAULT_POMODORO_PRESETS = listOf(
            PomodoroPreset("Sprint 15/3", focusMinutes = 15, shortBreakMinutes = 3, longBreakMinutes = 10),
            PomodoroPreset("Classic 25/5", focusMinutes = 25, shortBreakMinutes = 5, longBreakMinutes = 15),
            PomodoroPreset("Deep 45/10", focusMinutes = 45, shortBreakMinutes = 10, longBreakMinutes = 20),
            PomodoroPreset("Lecture 50/10", focusMinutes = 50, shortBreakMinutes = 10, longBreakMinutes = 25)
        )
    }
}
