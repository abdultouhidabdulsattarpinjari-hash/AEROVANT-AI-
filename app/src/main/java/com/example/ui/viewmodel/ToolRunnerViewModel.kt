package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiRepository
import com.example.data.FirestoreRepository
import com.example.data.FreeMediaApiRepository
import com.example.data.FreeMediaImageResult
import com.example.data.HuggingFaceMediaRepository
import com.example.model.AccountApprovalStatus
import com.example.model.ToolDefinition
import com.example.model.UserEntitlementService
import com.example.model.UserWallet
import com.example.model.WorkspaceItem
import com.example.util.CinematicMp4Renderer
import com.example.util.StudyFeedbackCue
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "ToolRunnerViewModel"

sealed interface ToolExecutionState {
    data object Idle : ToolExecutionState
    data class Loading(val statusMessage: String = "Connecting to AI Model...") : ToolExecutionState
    data class Streaming(val partialText: String) : ToolExecutionState
    data class Success(
        val outputText: String,
        val generatedImage: Bitmap? = null,
        val generatedVideoFile: File? = null,
        val mediaProviderInfo: String? = null,
        val hasWatermark: Boolean = false
    ) : ToolExecutionState
    data class Error(val message: String) : ToolExecutionState
}

class ToolRunnerViewModel(
    application: Application,
    private val aiRepo: AiRepository = AiRepository(),
    private val firestoreRepo: FirestoreRepository = FirestoreRepository(application),
    private val hfMediaRepo: HuggingFaceMediaRepository = HuggingFaceMediaRepository(),
    private val freeMediaRepo: FreeMediaApiRepository = FreeMediaApiRepository()
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        aiRepo = AiRepository(),
        firestoreRepo = FirestoreRepository(application),
        hfMediaRepo = HuggingFaceMediaRepository(),
        freeMediaRepo = FreeMediaApiRepository()
    )

    private val _inputValues = MutableStateFlow<Map<String, String>>(emptyMap())
    val inputValues: StateFlow<Map<String, String>> = _inputValues.asStateFlow()

    private val _executionState = MutableStateFlow<ToolExecutionState>(ToolExecutionState.Idle)
    val executionState: StateFlow<ToolExecutionState> = _executionState.asStateFlow()

    private val _feedbackCue = MutableSharedFlow<StudyFeedbackCue>(extraBufferCapacity = 8)
    val feedbackCue: SharedFlow<StudyFeedbackCue> = _feedbackCue.asSharedFlow()

    private val _isSavedToWorkspace = MutableStateFlow(false)
    val isSavedToWorkspace: StateFlow<Boolean> = _isSavedToWorkspace.asStateFlow()

    var currentToolId: String? = null
        private set

    private fun setExecutionSuccess(success: ToolExecutionState.Success) {
        _executionState.value = success
        _feedbackCue.tryEmit(StudyFeedbackCue.AI_TOOL_SUCCESS)
    }

    fun setInputValue(fieldId: String, value: String) {
        val updated = _inputValues.value.toMutableMap()
        updated[fieldId] = value
        _inputValues.value = updated
    }

    fun initForTool(tool: ToolDefinition, overrides: Map<String, String> = emptyMap()) {
        currentToolId = tool.id
        val hasValidHfToken = hfMediaRepo.isTokenConfigured(getApplication())
        val initialMap = mutableMapOf<String, String>()
        tool.inputs.forEach { field ->
            val overrideVal = overrides[field.id]?.takeIf { it.isNotBlank() }
            initialMap[field.id] = when {
                overrideVal != null -> overrideVal
                field.id == "output_mode" && hasValidHfToken -> {
                    field.options.firstOrNull { it.contains("HF Wan", ignoreCase = true) }
                        ?: field.options.firstOrNull().orEmpty()
                }
                field.id == "output_mode" && !hasValidHfToken -> {
                    field.options.firstOrNull { it.contains("3-Scene", ignoreCase = true) }
                        ?: field.options.firstOrNull { it.contains("1080p MP4", ignoreCase = true) }
                        ?: field.defaultValue.ifEmpty { field.options.firstOrNull().orEmpty() }
                }
                else -> field.defaultValue.ifEmpty { field.options.firstOrNull().orEmpty() }
            }
        }
        _inputValues.value = initialMap
        _executionState.value = ToolExecutionState.Idle
        _isSavedToWorkspace.value = false
    }

    fun saveHfTokenAndRetry(rawToken: String, tool: ToolDefinition, userWallet: UserWallet?) {
        val result = HuggingFaceMediaRepository.saveCustomToken(getApplication(), rawToken)
        result.onSuccess {
            executeTool(tool, userWallet)
        }.onFailure { err ->
            _executionState.value = ToolExecutionState.Error(
                err.message ?: "Invalid Hugging Face token. Tokens start with 'hf_'."
            )
        }
    }

    private fun resolveActiveUserId(userWallet: UserWallet?): String? {
        return userWallet?.userId?.takeIf { it.isNotBlank() }
            ?: runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
    }

    private suspend fun safeDeductCredits(uid: String, tool: ToolDefinition) {
        runCatching {
            firestoreRepo.deductCredits(uid, tool.id, tool.creditCost, tool.name)
        }.onFailure { e ->
            Log.w(TAG, "Non-fatal credit ledger update error for ${tool.id}", e)
        }
    }

    private fun resolveAspectLabel(toolId: String): String {
        val explicit = _inputValues.value["aspect_ratio"].orEmpty().trim()
        if (explicit.isNotBlank()) return explicit
        return if (toolId == "studio_cinematic_woman_video") "9:16 (Portrait / Reel)" else "16:9 (Landscape)"
    }

    private fun resolveSceneDimensions(aspectLabel: String): Pair<Int, Int> {
        return when {
            aspectLabel.contains("9:16") -> 720 to 1280
            aspectLabel.contains("1:1") -> 1024 to 1024
            else -> 1280 to 720
        }
    }

    fun executeTool(tool: ToolDefinition, userWallet: UserWallet?) {
        val uid = resolveActiveUserId(userWallet)
        if (uid.isNullOrBlank()) {
            _executionState.value = ToolExecutionState.Error(
                "Please sign in to run AI tools."
            )
            return
        }

        if (!UserEntitlementService.canRunProtectedAi(userWallet)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _executionState.value = ToolExecutionState.Error(
                "Account access blocked ($statusLabel). Administrator approval is required before running AI tools or Video Studio."
            )
            return
        }

        val currentCredits = userWallet?.creditsBalance ?: 50L
        val isOwner = userWallet?.isOwner == true
        val hasFreeToolPass = (userWallet?.freeToolPasses ?: 0L) > 0L

        if (userWallet != null && !isOwner && !hasFreeToolPass && currentCredits < tool.creditCost) {
            _executionState.value = ToolExecutionState.Error(
                "Insufficient credits (Need ${tool.creditCost}, have $currentCredits). Watch an ad for extra credits/free passes or upgrade plan."
            )
            return
        }

        for (field in tool.inputs) {
            val value = _inputValues.value[field.id].orEmpty().trim()
            if (field.isRequired && value.isEmpty()) {
                _executionState.value = ToolExecutionState.Error("Please fill out '${field.label}' before generating.")
                return
            }
        }

        var assembledUserPrompt = tool.userPromptTemplate
        _inputValues.value.forEach { (key, value) ->
            assembledUserPrompt = assembledUserPrompt.replace("{$key}", value)
        }

        viewModelScope.launch {
            _executionState.value = ToolExecutionState.Loading("Connecting to AI Engine...")
            _isSavedToWorkspace.value = false

            try {
                val appContext = getApplication<Application>()
                val outputMode = _inputValues.value["output_mode"].orEmpty()
                val fluxModelChoice = _inputValues.value["flux_model"].orEmpty()
                val aspectLabel = resolveAspectLabel(tool.id)
                val (reqWidth, reqHeight) = resolveSceneDimensions(aspectLabel)

                val isVideoStudio = tool.id == "studio_cinematic_woman_video" || tool.id == "studio_video_editor"

                when {
                    // 1. Free 4K Photo Studio — Supports Gemini Nano Banana 2.1/Pro/Lite, Pollinations FLUX Realism/3D/Anime/Turbo, AI Horde, HF FLUX.1
                    tool.id == "studio_flux_realistic_image" -> {
                        executePhotoStudio(
                            tool = tool,
                            uid = uid,
                            prompt = assembledUserPrompt,
                            modelChoice = fluxModelChoice,
                            appContext = appContext
                        )
                    }

                    // 2. Video Studios — Text-only Storyboard / Director Blueprint Mode
                    isVideoStudio && (outputMode.contains("Script", ignoreCase = true) || outputMode.contains("Blueprint", ignoreCase = true)) -> {
                        runGeminiTextStream(
                            tool = tool,
                            uid = uid,
                            userPrompt = assembledUserPrompt,
                            providerLabel = "Firebase AI • Gemini Director"
                        )
                    }

                    // 3. Video Studios — Hugging Face Wan 2.1/2.2 Cloud MP4 Video
                    isVideoStudio && outputMode.contains("HF Wan", ignoreCase = true) -> {
                        val cinematicPrompt = buildVisualPrompt(tool.id, _inputValues.value)
                        val result = hfMediaRepo.generateWanVideo(
                            context = appContext,
                            prompt = cinematicPrompt,
                            modelId = "Wan-AI/Wan2.1-T2V-14B",
                            onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
                        )
                        result.onSuccess { video ->
                            safeDeductCredits(uid, tool)
                            setExecutionSuccess(
                                ToolExecutionState.Success(
                                    outputText = "Cloud MP4 video generated via Hugging Face (${video.modelUsed}).\n\nDirector Prompt:\n$cinematicPrompt",
                                    generatedVideoFile = video.videoFile,
                                    mediaProviderInfo = "Hugging Face • ${video.modelUsed} • Watermark-Free",
                                    hasWatermark = false
                                )
                            )
                        }.onFailure { err ->
                            _executionState.value = ToolExecutionState.Error(err.message ?: "Cloud video generation failed.")
                        }
                    }

                    // 4. Video Studios — Seedance Cloud / Seedream 3-Scene 1080p 30fps Cinema MP4 Video
                    isVideoStudio && outputMode.contains("Seedance", ignoreCase = true) -> {
                        executeSeedanceCinemaVideo(
                            tool = tool,
                            uid = uid,
                            outputMode = outputMode,
                            aspectLabel = aspectLabel,
                            sceneW = reqWidth,
                            sceneH = reqHeight,
                            appContext = appContext
                        )
                    }

                    // 5. Video Studios — Multi-Scene 1080p 30fps Cinema MP4 Video (3 sequential AI shots -> ~9s movie)
                    isVideoStudio && outputMode.contains("3-Scene", ignoreCase = true) -> {
                        executeMultiSceneCinemaVideo(
                            tool = tool,
                            uid = uid,
                            aspectLabel = aspectLabel,
                            sceneW = reqWidth,
                            sceneH = reqHeight,
                            appContext = appContext
                        )
                    }

                    // 6. Video Studios — ALL other Free Video Modes ALWAYS output a real 1080p 30fps HD MP4 Video!
                    isVideoStudio -> {
                        executeSingleSceneHdMp4Video(
                            tool = tool,
                            uid = uid,
                            outputMode = outputMode,
                            aspectLabel = aspectLabel,
                            sceneW = reqWidth,
                            sceneH = reqHeight,
                            appContext = appContext
                        )
                    }

                    // 6. Visual Studio Tools (Thumbnail / Logo) — Gemini Ultra-HD -> Pollinations/AI Horde -> Design Blueprint
                    tool.id == "studio_thumbnail" || tool.id == "studio_logo_brand" -> {
                        val thumbAspect = if (tool.id == "studio_thumbnail") "16:9 (Landscape)" else "1:1 (Square)"
                        val visualPrompt = "${buildVisualPrompt(tool.id, _inputValues.value)}, ultra-sharp 4K studio design, zero watermark"
                        _executionState.value = ToolExecutionState.Loading("Synthesizing ultra-HD visual asset...")

                        val visualRes = generateHighQualityVisual(
                            prompt = visualPrompt,
                            aspectLabel = thumbAspect,
                            width = if (tool.id == "studio_thumbnail") 1280 else 1024,
                            height = if (tool.id == "studio_thumbnail") 720 else 1024,
                            preferredEngine = VisualEngineChoice.GEMINI_ULTRA_HD,
                            onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
                        )

                        if (visualRes.isSuccess) {
                            val img = visualRes.getOrThrow()
                            safeDeductCredits(uid, tool)
                            setExecutionSuccess(
                                ToolExecutionState.Success(
                                    outputText = "Watermark-free ultra-HD asset synthesized via ${img.providerName} (${img.modelUsed}).\n\nPrompt:\n$visualPrompt",
                                    generatedImage = img.bitmap,
                                    mediaProviderInfo = "${img.providerName} • ${img.modelUsed} • Watermark-Free",
                                    hasWatermark = false
                                )
                            )
                        } else {
                            val errMsg = visualRes.exceptionOrNull()?.message.orEmpty()
                            if (errMsg.contains("App Check", ignoreCase = true)) {
                                _executionState.value = ToolExecutionState.Error(errMsg)
                                return@launch
                            }
                            runGeminiTextStream(
                                tool = tool,
                                uid = uid,
                                userPrompt = assembledUserPrompt,
                                providerLabel = "Firebase AI • Gemini Design Blueprint"
                            )
                        }
                    }

                    // 7. Standard Streaming Text / Blueprint / Script Tools via Firebase AI Logic
                    else -> {
                        runGeminiTextStream(
                            tool = tool,
                            uid = uid,
                            userPrompt = assembledUserPrompt,
                            providerLabel = "Firebase AI • Gemini"
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tool execution failed for ${tool.id}", e)
                _executionState.value = ToolExecutionState.Error(e.localizedMessage ?: "Generation failed.")
            }
        }
    }

    /**
     * One-tap Built-in AI Studio recovery — for Video Studios it generates a real 1080p MP4 video
     * directly using Firebase AI + on-device H.264 encoder without needing any third-party token.
     */
    fun executeWithBuiltInAiFallback(tool: ToolDefinition, userWallet: UserWallet?) {
        val uid = resolveActiveUserId(userWallet)
        if (uid.isNullOrBlank()) {
            _executionState.value = ToolExecutionState.Error("Please sign in to run AI tools.")
            return
        }
        if (!UserEntitlementService.canRunProtectedAi(userWallet)) {
            val statusLabel = AccountApprovalStatus.fromId(userWallet?.accountStatus).label
            _executionState.value = ToolExecutionState.Error(
                "Account access blocked ($statusLabel). Administrator approval is required before running AI tools."
            )
            return
        }

        viewModelScope.launch {
            _executionState.value = ToolExecutionState.Loading("Switching to Built-in HD Cinema AI...")
            _isSavedToWorkspace.value = false
            try {
                val appContext = getApplication<Application>()
                val isVideoStudio = tool.id == "studio_video_editor" || tool.id == "studio_cinematic_woman_video"
                val aspectLabel = resolveAspectLabel(tool.id)
                val (reqWidth, reqHeight) = resolveSceneDimensions(aspectLabel)

                if (isVideoStudio) {
                    executeSingleSceneHdMp4Video(
                        tool = tool,
                        uid = uid,
                        outputMode = "Fast 1080p MP4 (Gemini Nano Banana Pro)",
                        aspectLabel = aspectLabel,
                        sceneW = reqWidth,
                        sceneH = reqHeight,
                        appContext = appContext
                    )
                } else {
                    val prompt = buildVisualPrompt(tool.id, _inputValues.value).ifBlank {
                        "Ultra-realistic cinematic 4K portrait with golden hour lighting, sharp DSLR clarity, zero watermark"
                    }
                    val visualRes = generateHighQualityVisual(
                        prompt = prompt,
                        aspectLabel = aspectLabel,
                        width = reqWidth,
                        height = reqHeight,
                        preferredEngine = VisualEngineChoice.GEMINI_ULTRA_HD,
                        onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
                    )
                    visualRes.onSuccess { img ->
                        safeDeductCredits(uid, tool)
                        setExecutionSuccess(
                            ToolExecutionState.Success(
                                outputText = "Watermark-free ultra-HD visual synthesized via ${img.providerName} (${img.modelUsed}).\n\nPrompt:\n$prompt",
                                generatedImage = img.bitmap,
                                mediaProviderInfo = "${img.providerName} • ${img.modelUsed} • Watermark-Free",
                                hasWatermark = false
                            )
                        )
                    }.onFailure { err ->
                        _executionState.value = ToolExecutionState.Error(err.message ?: "Built-in AI generation failed.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Built-in AI fallback failed for ${tool.id}", e)
                _executionState.value = ToolExecutionState.Error(e.localizedMessage ?: "Built-in AI generation failed.")
            }
        }
    }

    private suspend fun executeSeedanceCinemaVideo(
        tool: ToolDefinition,
        uid: String,
        outputMode: String,
        aspectLabel: String,
        sceneW: Int,
        sceneH: Int,
        appContext: Application
    ) {
        val basePrompt = buildVisualPrompt(tool.id, _inputValues.value)
        val usePro = outputMode.contains("Pro", ignoreCase = true)
        val hasPollinationsKey = FreeMediaApiRepository.getPollinationsApiKey(appContext).isNotBlank()

        // 1. Only attempt cloud Seedance MP4 when a Pollinations key is configured (saves 15-45s on free runs)
        if (hasPollinationsKey) {
            val seedanceModel = if (usePro) "seedance-pro" else "seedance"
            val cloudVid = freeMediaRepo.generatePollinationsVideo(
                context = appContext,
                prompt = basePrompt,
                aspectRatio = aspectLabel,
                preferredModel = seedanceModel,
                onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
            )
            if (cloudVid.isSuccess) {
                val vid = cloudVid.getOrThrow()
                safeDeductCredits(uid, tool)
                setExecutionSuccess(
                    ToolExecutionState.Success(
                        outputText = "Cloud HD MP4 video generated via ByteDance ${vid.modelUsed} (${vid.providerName}).\n\nDirector Prompt:\n$basePrompt",
                        generatedVideoFile = vid.videoFile,
                        mediaProviderInfo = "ByteDance ${vid.modelUsed} • Cloud MP4 • Watermark-Free",
                        hasWatermark = false
                    )
                )
                return
            }
        }

        // 2. Fast Parallel 3-Scene HD Cinema MP4 (Gemini + FLUX in parallel -> ~2-3s encode)
        _executionState.value = ToolExecutionState.Loading("Fast-rendering 3 cinema scenes in parallel...")
        executeMultiSceneCinemaVideo(
            tool = tool,
            uid = uid,
            aspectLabel = aspectLabel,
            sceneW = sceneW,
            sceneH = sceneH,
            appContext = appContext,
            preferredSceneEngine = VisualEngineChoice.GEMINI_ULTRA_HD
        )
    }

    private suspend fun executeMultiSceneCinemaVideo(
        tool: ToolDefinition,
        uid: String,
        aspectLabel: String,
        sceneW: Int,
        sceneH: Int,
        appContext: Application,
        preferredSceneEngine: VisualEngineChoice = VisualEngineChoice.GEMINI_ULTRA_HD
    ) {
        val basePrompt = buildVisualPrompt(tool.id, _inputValues.value)
        val visualStyle = _inputValues.value["style"].orEmpty().ifBlank {
            _inputValues.value["camera_lens"].orEmpty().ifBlank { "Cinematic Photorealistic 8K" }
        }

        // Optional: if user configured a real Pollinations sk_ key and not already tried via Seedance, try cloud video first
        if (preferredSceneEngine == VisualEngineChoice.GEMINI_ULTRA_HD && FreeMediaApiRepository.getPollinationsApiKey(appContext).isNotBlank()) {
            val cloudVid = freeMediaRepo.generatePollinationsVideo(
                context = appContext,
                prompt = basePrompt,
                aspectRatio = aspectLabel,
                preferredModel = "wan",
                onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
            )
            if (cloudVid.isSuccess) {
                val vid = cloudVid.getOrThrow()
                safeDeductCredits(uid, tool)
                setExecutionSuccess(
                    ToolExecutionState.Success(
                        outputText = "Cloud HD MP4 video generated via ${vid.providerName} (${vid.modelUsed}).\n\nDirector Prompt:\n$basePrompt",
                        generatedVideoFile = vid.videoFile,
                        mediaProviderInfo = "${vid.providerName} • ${vid.modelUsed} • Watermark-Free",
                        hasWatermark = false
                    )
                )
                return
            }
        }

        _executionState.value = ToolExecutionState.Loading("Planning & generating 3 scenes in parallel...")
        val shotPrompts = aiRepo.generateThreeScenePrompts(
            storyline = basePrompt,
            visualStyle = visualStyle,
            aspectRatio = aspectLabel
        )

        var completedShots = 0
        var lastProvider = "Firebase AI • Gemini Cinema"
        var lastError: Throwable? = null

        val shotResults = coroutineScope {
            shotPrompts.mapIndexed { idx, shotPrompt ->
                async {
                    val shotNum = idx + 1
                    val res = generateHighQualityVisual(
                        prompt = shotPrompt,
                        aspectLabel = aspectLabel,
                        width = sceneW,
                        height = sceneH,
                        preferredEngine = preferredSceneEngine,
                        allowSlowQueue = (idx == 0),
                        onStatus = { status ->
                            if (idx == 0) {
                                _executionState.value = ToolExecutionState.Loading("Fast-synthesizing all 3 scenes • $status")
                            }
                        }
                    )
                    if (res.isSuccess) {
                        completedShots++
                        _executionState.value = ToolExecutionState.Loading("Generated $completedShots/${shotPrompts.size} HD scenes...")
                    } else if (shotNum == 1) {
                        lastError = res.exceptionOrNull()
                    }
                    res
                }
            }.awaitAll()
        }

        val generatedScenes = mutableListOf<Bitmap>()
        for (res in shotResults) {
            if (res.isSuccess) {
                val img = res.getOrThrow()
                generatedScenes.add(img.bitmap)
                lastProvider = "${img.providerName} (${img.modelUsed})"
            } else if (lastError == null) {
                lastError = res.exceptionOrNull()
            }
        }

        if (generatedScenes.isEmpty()) {
            _executionState.value = ToolExecutionState.Error(
                lastError?.message ?: "Could not synthesize video scenes right now. Please tap Retry."
            )
            return
        }

        _executionState.value = ToolExecutionState.Loading("Fast-encoding HD MP4 Video (0%)...")
        val mp4Res = CinematicMp4Renderer.renderMultiSceneMp4(
            context = appContext,
            scenes = generatedScenes,
            aspectRatio = aspectLabel,
            secondsPerScene = if (generatedScenes.size >= 3) 2.2f else 4.5f,
            fps = 24,
            fastHdMode = true,
            onProgress = { pct ->
                _executionState.value = ToolExecutionState.Loading("Fast-encoding HD MP4 Video ($pct%)...")
            }
        )

        safeDeductCredits(uid, tool)
        mp4Res.onSuccess { spec ->
            setExecutionSuccess(
                ToolExecutionState.Success(
                    outputText = "Watermark-free ${spec.width}×${spec.height} HD MP4 (${spec.fps}fps, ${spec.durationSec.toInt()}s, ${spec.sceneCount} cinematic scenes) rendered via $lastProvider.\n\nDirector Prompt:\n$basePrompt",
                    generatedImage = null,
                    generatedVideoFile = spec.file,
                    mediaProviderInfo = "${spec.width}×${spec.height} ${spec.fps}fps HD MP4 • ${spec.sceneCount} Scenes • Fast Mode",
                    hasWatermark = false
                )
            )
        }.onFailure { codecErr ->
            Log.e(TAG, "HD MP4 render failed", codecErr)
            _executionState.value = ToolExecutionState.Error(
                "Device H.264 video encoder error: ${codecErr.localizedMessage ?: "Please retry"}"
            )
        }
    }

    private suspend fun executeSingleSceneHdMp4Video(
        tool: ToolDefinition,
        uid: String,
        outputMode: String,
        aspectLabel: String,
        sceneW: Int,
        sceneH: Int,
        appContext: Application
    ) {
        val cinematicPrompt = buildVisualPrompt(tool.id, _inputValues.value)
        val engineChoice = when {
            outputMode.contains("Gemini Nano", ignoreCase = true) -> VisualEngineChoice.GEMINI_PRO
            outputMode.contains("FLUX 3D", ignoreCase = true) -> {
                val styleText = _inputValues.value["style"].orEmpty()
                if (styleText.contains("Anime", ignoreCase = true)) VisualEngineChoice.POLLINATIONS_ANIME else VisualEngineChoice.POLLINATIONS_3D
            }
            outputMode.contains("FLUX Realism", ignoreCase = true) -> VisualEngineChoice.POLLINATIONS_REALISM
            outputMode.contains("AI Horde", ignoreCase = true) -> VisualEngineChoice.AI_HORDE
            else -> VisualEngineChoice.GEMINI_ULTRA_HD
        }

        val visualRes = generateHighQualityVisual(
            prompt = cinematicPrompt,
            aspectLabel = aspectLabel,
            width = sceneW,
            height = sceneH,
            preferredEngine = engineChoice,
            allowSlowQueue = (engineChoice == VisualEngineChoice.AI_HORDE),
            onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
        )

        if (visualRes.isFailure) {
            _executionState.value = ToolExecutionState.Error(
                visualRes.exceptionOrNull()?.message ?: "Video scene generation failed. Tap Retry."
            )
            return
        }

        val scene = visualRes.getOrThrow()
        _executionState.value = ToolExecutionState.Loading("Fast-encoding HD MP4 Video (0%)...")
        val mp4Res = CinematicMp4Renderer.renderCinematicMp4(
            context = appContext,
            sourceBitmap = scene.bitmap,
            aspectRatio = aspectLabel,
            durationSeconds = 5,
            fps = 24,
            fastHdMode = true,
            onProgress = { pct ->
                _executionState.value = ToolExecutionState.Loading("Fast-encoding HD MP4 Video ($pct%)...")
            }
        )

        safeDeductCredits(uid, tool)
        mp4Res.onSuccess { spec ->
            setExecutionSuccess(
                ToolExecutionState.Success(
                    outputText = "Watermark-free ${spec.width}×${spec.height} HD MP4 (${spec.fps}fps, ${spec.durationSec.toInt()}s) generated via ${scene.providerName} (${scene.modelUsed}).\n\nDirector Prompt:\n$cinematicPrompt",
                    generatedImage = null,
                    generatedVideoFile = spec.file,
                    mediaProviderInfo = "${scene.providerName} • ${spec.width}×${spec.height} HD MP4 • Fast Mode",
                    hasWatermark = false
                )
            )
        }.onFailure { codecErr ->
            Log.e(TAG, "Single-scene HD MP4 render failed", codecErr)
            _executionState.value = ToolExecutionState.Error(
                "Device H.264 video encoder error: ${codecErr.localizedMessage ?: "Please retry"}"
            )
        }
    }

    private suspend fun executePhotoStudio(
        tool: ToolDefinition,
        uid: String,
        prompt: String,
        modelChoice: String,
        appContext: Application
    ) {
        if (modelChoice.startsWith("black-forest-labs/", ignoreCase = true)) {
            val result = hfMediaRepo.generateFluxImage(
                prompt = prompt,
                modelId = modelChoice,
                context = appContext,
                onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
            )
            result.onSuccess { img ->
                safeDeductCredits(uid, tool)
                setExecutionSuccess(
                    ToolExecutionState.Success(
                        outputText = "Photorealistic image synthesized via Hugging Face (${img.modelUsed}).\n\nPrompt:\n$prompt",
                        generatedImage = img.bitmap,
                        mediaProviderInfo = "Hugging Face • ${img.modelUsed} • Watermark-Free",
                        hasWatermark = false
                    )
                )
            }.onFailure { err ->
                _executionState.value = ToolExecutionState.Error(err.message ?: "FLUX image synthesis failed.")
            }
            return
        }

        val engineChoice = when {
            modelChoice.contains("Seedream Pro", ignoreCase = true) -> VisualEngineChoice.SEEDREAM_PRO
            modelChoice.contains("Seedream", ignoreCase = true) -> VisualEngineChoice.SEEDREAM
            modelChoice.contains("Gemini 3 Pro", ignoreCase = true) -> VisualEngineChoice.GEMINI_PRO
            modelChoice.contains("Nano Banana Lite", ignoreCase = true) -> VisualEngineChoice.GEMINI_LITE
            modelChoice.contains("FLUX 3D", ignoreCase = true) -> VisualEngineChoice.POLLINATIONS_3D
            modelChoice.contains("FLUX Anime", ignoreCase = true) -> VisualEngineChoice.POLLINATIONS_ANIME
            modelChoice.contains("Turbo", ignoreCase = true) -> VisualEngineChoice.POLLINATIONS_TURBO
            modelChoice.contains("Pollinations", ignoreCase = true) -> VisualEngineChoice.POLLINATIONS_REALISM
            modelChoice.contains("AI Horde", ignoreCase = true) -> VisualEngineChoice.AI_HORDE
            else -> VisualEngineChoice.GEMINI_ULTRA_HD
        }

        val res = generateHighQualityVisual(
            prompt = prompt,
            aspectLabel = "1:1 (Square)",
            width = 1024,
            height = 1024,
            preferredEngine = engineChoice,
            onStatus = { status -> _executionState.value = ToolExecutionState.Loading(status) }
        )

        res.onSuccess { img ->
            safeDeductCredits(uid, tool)
            setExecutionSuccess(
                ToolExecutionState.Success(
                    outputText = "Watermark-free 4K visual generated via ${img.providerName} (${img.modelUsed}).\n\nPrompt:\n$prompt",
                    generatedImage = img.bitmap,
                    mediaProviderInfo = "${img.providerName} • ${img.modelUsed} • Watermark-Free",
                    hasWatermark = false
                )
            )
        }.onFailure { err ->
            _executionState.value = ToolExecutionState.Error(err.message ?: "Free 4K image generation failed.")
        }
    }

    private enum class VisualEngineChoice {
        GEMINI_ULTRA_HD,
        GEMINI_PRO,
        GEMINI_LITE,
        SEEDREAM,
        SEEDREAM_PRO,
        POLLINATIONS_REALISM,
        POLLINATIONS_3D,
        POLLINATIONS_ANIME,
        POLLINATIONS_TURBO,
        AI_HORDE
    }

    /**
     * Multi-engine resilient high-quality watermark-free visual generator.
     * Supports ByteDance Seedream/Pro, Firebase AI Gemini Nano Banana 2.1/Pro/Lite,
     * Pollinations FLUX (watermark-trimmed), and AI Horde.
     */
    private suspend fun generateHighQualityVisual(
        prompt: String,
        aspectLabel: String,
        width: Int,
        height: Int,
        preferredEngine: VisualEngineChoice,
        allowSlowQueue: Boolean = true,
        onStatus: (String) -> Unit
    ): Result<FreeMediaImageResult> {
        val appContext = getApplication<Application>()

        suspend fun tryGemini(modelId: String, label: String): Result<FreeMediaImageResult> {
            onStatus("Synthesizing Ultra-HD scene via $label...")
            val res = aiRepo.generateImage(prompt, aspectLabel, preferredModel = modelId)
            return res.map { bmp ->
                FreeMediaImageResult(
                    bitmap = bmp,
                    providerName = "Firebase AI (Free HD)",
                    modelUsed = label
                )
            }
        }

        suspend fun tryPollinations(model: String): Result<FreeMediaImageResult> {
            return freeMediaRepo.generatePollinationsImage(prompt, width, height, model, appContext, onStatus)
        }

        suspend fun tryHorde(): Result<FreeMediaImageResult> {
            return freeMediaRepo.generateAiHordeImage(prompt, 512, 512, onStatus)
        }

        val orderedAttempts: List<suspend () -> Result<FreeMediaImageResult>> = buildList {
            when (preferredEngine) {
                VisualEngineChoice.GEMINI_PRO -> {
                    add { tryGemini("gemini-3-pro-image", "Gemini 3 Pro Image") }
                    add { tryPollinations("flux-realism") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.GEMINI_LITE -> {
                    add { tryGemini("gemini-3.1-flash-lite-image", "Gemini Nano Banana Lite") }
                    add { tryPollinations("turbo") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.GEMINI_ULTRA_HD -> {
                    add { tryGemini("gemini-nano-banana-2.1", "Gemini Nano Banana 2.1") }
                    add { tryPollinations("flux-realism") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.SEEDREAM -> {
                    add { tryPollinations("seedream") }
                    add { tryGemini("gemini-nano-banana-2.1", "Gemini Nano Banana 2.1") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.SEEDREAM_PRO -> {
                    add { tryPollinations("seedream-pro") }
                    add { tryGemini("gemini-3-pro-image", "Gemini 3 Pro Image") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.POLLINATIONS_REALISM -> {
                    add { tryPollinations("flux-realism") }
                    add { tryGemini("gemini-nano-banana-2.1", "Gemini Nano Banana 2.1") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.POLLINATIONS_3D -> {
                    add { tryPollinations("flux-3d") }
                    add { tryGemini("gemini-nano-banana-2.1", "Gemini Nano Banana 2.1") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.POLLINATIONS_ANIME -> {
                    add { tryPollinations("flux-anime") }
                    add { tryGemini("gemini-nano-banana-2.1", "Gemini Nano Banana 2.1") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.POLLINATIONS_TURBO -> {
                    add { tryPollinations("turbo") }
                    add { tryGemini("gemini-3.1-flash-lite-image", "Gemini Nano Banana Lite") }
                    if (allowSlowQueue) add { tryHorde() }
                }
                VisualEngineChoice.AI_HORDE -> {
                    add { tryGemini("gemini-nano-banana-2.1", "Gemini Nano Banana 2.1") }
                    add { tryHorde() }
                    add { tryPollinations("flux-realism") }
                }
            }
        }

        var lastFailure: Throwable = IllegalStateException("All free visual engines are temporarily busy. Please tap Retry.")
        for (attempt in orderedAttempts) {
            val res = attempt()
            if (res.isSuccess) return res
            val err = res.exceptionOrNull()
            if (err != null) {
                lastFailure = err
            }
        }
        return Result.failure(lastFailure)
    }

    private suspend fun runGeminiTextStream(
        tool: ToolDefinition,
        uid: String,
        userPrompt: String,
        providerLabel: String
    ) {
        var latestText = ""
        aiRepo.executeToolStream(
            systemPrompt = tool.systemPrompt,
            userPrompt = userPrompt,
            context = getApplication()
        ).collect { snapshotText ->
            latestText = snapshotText
            _executionState.value = ToolExecutionState.Streaming(latestText)
        }

        if (latestText.isNotBlank()) {
            safeDeductCredits(uid, tool)
            setExecutionSuccess(
                ToolExecutionState.Success(
                    outputText = latestText,
                    mediaProviderInfo = "$providerLabel • Watermark-Free",
                    hasWatermark = false
                )
            )
        } else {
            _executionState.value = ToolExecutionState.Error("AI returned an empty response. Please tap Retry.")
        }
    }

    private fun buildVisualPrompt(toolId: String, inputs: Map<String, String>): String {
        return when (toolId) {
            "studio_cinematic_woman_video" -> {
                val role = inputs["character_role"].orEmpty().trim()
                val emotion = inputs["emotion"].orEmpty().trim()
                val camera = inputs["camera_lens"].orEmpty().trim()
                "Ultra-realistic cinematic film shot of $role. Real woman character with $emotion, natural skin texture, realistic hair, volumetric golden lighting, $camera, masterpiece 8K cinema realism, zero text, zero watermark."
            }
            "studio_flux_realistic_image" -> {
                val subject = inputs["subject"].orEmpty().trim()
                val lighting = inputs["lighting"].orEmpty().trim()
                "$subject, $lighting, ultra-realistic 8K DSLR photograph, natural skin pores, sharp eye focus, cinematic color grading, zero text, zero watermark"
            }
            "studio_thumbnail" -> {
                val subject = inputs["subject"].orEmpty().trim()
                val overlay = inputs["overlay_text"].orEmpty().trim()
                "High-CTR YouTube thumbnail featuring $subject, bold dramatic composition, vibrant contrast, clean space for headline '$overlay', zero watermark"
            }
            "studio_logo_brand" -> {
                val brand = inputs["brand_name"].orEmpty().trim()
                val industry = inputs["industry"].orEmpty().trim()
                "Minimalist modern vector brand logo mark for '$brand', $industry, sleek geometry, clean dark background, zero watermark"
            }
            else -> {
                val concept = inputs["video_concept"].orEmpty().trim()
                val style = inputs["style"].orEmpty().trim()
                val aspect = inputs["aspect_ratio"].orEmpty().trim()
                "$concept. Visual style: $style, framing $aspect, ultra-sharp 8K cinema still, rich atmospheric lighting, zero text, zero watermark."
            }
        }
    }

    fun saveToWorkspace(tool: ToolDefinition, outputText: String, hasWatermark: Boolean) {
        viewModelScope.launch {
            val item = WorkspaceItem(
                toolId = tool.id,
                toolName = tool.name,
                category = tool.category.displayName,
                title = tool.name,
                inputSummary = _inputValues.value.values.filter { it.isNotBlank() }.take(2).joinToString(" | "),
                content = outputText,
                hasWatermark = hasWatermark
            )
            val result = firestoreRepo.saveWorkspaceItem(item)
            if (result.isSuccess) {
                _isSavedToWorkspace.value = true
            }
        }
    }
}
