package com.example.videoeditor

import java.util.UUID

enum class EditorWorkspaceTab(val label: String) {
    TIMELINE("Edit"),
    EFFECTS_VFX("Effects & VFX"),
    CREATOR_AUDIO("YouTube & Audio"),
    EXPORT("Export")
}

enum class TrackType(val label: String, val isAudioTrack: Boolean = false) {
    VIDEO("Video"),
    IMAGE("Photo"),
    OVERLAY("Overlay"),
    TEXT("Text"),
    STICKER("Sticker"),
    EFFECT("Effect"),
    AUDIO("Audio", isAudioTrack = true),
    VOICEOVER("Voiceover", isAudioTrack = true),
    MUSIC("Music", isAudioTrack = true),
    SUBTITLE("Subtitle")
}

enum class AspectRatioPreset(val label: String, val ratioValue: Float, val widthRatio: Int, val heightRatio: Int) {
    RATIO_16_9("16:9", 16f / 9f, 16, 9),
    RATIO_9_16("9:16", 9f / 16f, 9, 16),
    RATIO_1_1("1:1", 1f, 1, 1),
    RATIO_4_5("4:5", 4f / 5f, 4, 5)
}

enum class VfxEffectPreset(val displayName: String, val category: String, val isPrimaryCard: Boolean = false) {
    NONE("Original", "None"),
    FIRE("Fire", "2D Particle VFX", isPrimaryCard = true),
    SMOKE("Smoke", "2D Particle VFX", isPrimaryCard = true),
    NEON("Neon", "2D Glow VFX", isPrimaryCard = true),
    SNOW("Snow", "2D Particle VFX", isPrimaryCard = true),
    RAIN("Rain", "2D Particle VFX", isPrimaryCard = true),
    GLITCH("Glitch", "Stylized"),
    RGB_SPLIT("RGB Split", "Stylized"),
    VHS("VHS", "Retro"),
    FILM_GRAIN("Film Grain", "Retro"),
    LENS_FLARE("Lens Flare", "Light"),
    GLOW("Glow", "Light"),
    SHAKE("Shake", "Motion"),
    FLASH("Flash", "Motion"),
    BLUR("Blur", "Optical"),
    BOKEH("Bokeh", "Optical"),
    LIGHT_LEAKS("Light Leaks", "Film"),
    FILM_BURN("Film Burn", "Film"),
    CHROMATIC_ABERRATION("Chromatic", "Optical"),
    SMOOTH_ZOOM("Smooth Zoom", "Motion"),
    MOTION_BLUR("Motion Blur", "Motion"),
    SPEED_RAMP("Speed Ramp", "Time"),
    SLOW_MOTION("Slow Motion", "Time")
}

enum class TransitionPreset(val displayName: String) {
    NONE("Cut"),
    FADE("Fade"),
    ZOOM("Zoom"),
    SLIDE("Slide"),
    ROTATE("Rotate"),
    BLUR("Blur")
}

enum class ExportResolution(val label: String, val longEdge: Int, val shortEdge: Int) {
    P480("480P", 854, 480),
    P720("720P", 1280, 720),
    P1080("1080P", 1920, 1080),
    K2("2K", 2560, 1440),
    K4("4K", 3840, 2160)
}

enum class ExportBitrateTier(val label: String, val bps: Int) {
    LOW("Low", 4_000_000),
    MEDIUM("Medium", 8_500_000),
    HIGH("High", 18_000_000)
}

data class ColorGradeSettings(
    val shadows: Float = 0f,       // -1f..1f
    val midtones: Float = 0f,      // -1f..1f
    val highlights: Float = 0f,    // -1f..1f
    val brightness: Float = 0f,    // -1f..1f
    val contrast: Float = 1f,      // 0.5f..1.8f
    val saturation: Float = 1f,    // 0f..2f
    val temperature: Float = 0f,   // -1f..1f
    val vignette: Float = 0.15f,   // 0f..1f
    val chromaKeyEnabled: Boolean = false,
    val chromaTolerance: Float = 0.28f
)

data class AudioTrackSettings(
    val masterVolume: Float = 1f,
    val musicVolume: Float = 0.7f,
    val voiceoverVolume: Float = 1f,
    val fadeInMs: Long = 350L,
    val fadeOutMs: Long = 500L,
    val muted: Boolean = false,
    val duckingEnabled: Boolean = true
)

data class SubtitleCue(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val text: String
)

data class TimelineClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val trackType: TrackType,
    val mediaUriString: String = "",
    val startMs: Long = 0L,
    val durationMs: Long = 5000L,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 5000L,
    val speed: Float = 1f,
    val reversed: Boolean = false,
    val rotationDeg: Int = 0,
    val zoomScale: Float = 1f,
    val textContent: String = "",
    val stickerEmoji: String = "",
    val vfxPreset: VfxEffectPreset = VfxEffectPreset.NONE,
    val transitionAfter: TransitionPreset = TransitionPreset.FADE
)

data class VideoProject(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Untitled Cinema Cut",
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
    val clips: List<TimelineClip> = defaultStarterClips(),
    val subtitles: List<SubtitleCue> = listOf(
        SubtitleCue(startMs = 0L, endMs = 3500L, text = "Create amazing content...")
    ),
    val colorGrade: ColorGradeSettings = ColorGradeSettings(),
    val audioSettings: AudioTrackSettings = AudioTrackSettings(),
    val activeVfx: VfxEffectPreset = VfxEffectPreset.NONE,
    val activeTransition: TransitionPreset = TransitionPreset.FADE,
    val snapEnabled: Boolean = true,
    val isDraft: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun totalDurationMs(): Long {
        val videoTrackEnd = clips
            .filter { it.trackType == TrackType.VIDEO || it.trackType == TrackType.IMAGE }
            .maxOfOrNull { it.startMs + (it.durationMs / it.speed.coerceAtLeast(0.25f)).toLong() }
            ?: 0L
        val anyTrackEnd = clips.maxOfOrNull { it.startMs + it.durationMs } ?: 0L
        return maxOf(videoTrackEnd, anyTrackEnd, 5000L)
    }

    companion object {
        fun defaultStarterClips(): List<TimelineClip> = listOf(
            TimelineClip(
                id = "clip_intro_1",
                title = "Mountain Scene",
                trackType = TrackType.VIDEO,
                startMs = 0L,
                durationMs = 8000L,
                trimEndMs = 8000L
            ),
            TimelineClip(
                id = "clip_audio_1",
                title = "Cinematic Synth Bed",
                trackType = TrackType.AUDIO,
                startMs = 0L,
                durationMs = 15000L,
                trimEndMs = 15000L
            ),
            TimelineClip(
                id = "clip_text_1",
                title = "Amazing Video",
                trackType = TrackType.TEXT,
                startMs = 500L,
                durationMs = 6000L,
                trimEndMs = 6000L,
                textContent = "Amazing Video"
            ),
            TimelineClip(
                id = "clip_sticker_1",
                title = "Spark Sticker",
                trackType = TrackType.STICKER,
                startMs = 1000L,
                durationMs = 5000L,
                trimEndMs = 5000L,
                stickerEmoji = "🔥"
            )
        )
    }
}

data class VideoTemplatePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val aspectRatio: AspectRatioPreset,
    val vfxPreset: VfxEffectPreset,
    val transitionPreset: TransitionPreset,
    val starterTitle: String
)

data class ExportConfig(
    val resolution: ExportResolution = ExportResolution.P1080,
    val fps: Int = 30,
    val bitrateTier: ExportBitrateTier = ExportBitrateTier.HIGH,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_16_9,
    val removeWatermarkRequested: Boolean = false
)

data class HardwareVideoCapability(
    val maxSupportedWidth: Int,
    val maxSupportedHeight: Int,
    val maxSupportedFps: Int,
    val supports2K: Boolean,
    val supports4K: Boolean,
    val codecSummary: String
)

data class ExportHistoryRecord(
    val id: String,
    val projectTitle: String,
    val resolutionLabel: String,
    val fps: Int,
    val aspectRatioLabel: String,
    val watermarked: Boolean,
    val outputUriString: String,
    val sizeBytes: Long,
    val exportedAtMs: Long
)
