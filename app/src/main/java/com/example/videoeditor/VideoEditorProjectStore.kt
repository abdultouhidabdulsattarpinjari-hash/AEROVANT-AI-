package com.example.videoeditor

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class VideoEditorProjectStore(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun projectsFile(): File = File(context.filesDir, PROJECTS_FILE)
    private fun recoveryFile(): File = File(context.filesDir, RECOVERY_FILE)
    private fun exportHistoryFile(): File = File(context.filesDir, EXPORT_HISTORY_FILE)

    fun loadProjects(): List<VideoProject> {
        return runCatching {
            val file = projectsFile()
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    add(projectFromJson(arr.getJSONObject(i)))
                }
            }.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveProject(project: VideoProject) {
        val updated = project.copy(updatedAtMs = System.currentTimeMillis())
        val existing = loadProjects().filterNot { it.id == updated.id }
        val combined = listOf(updated) + existing
        val arr = JSONArray()
        combined.take(40).forEach { arr.put(projectToJson(it)) }
        runCatching {
            projectsFile().writeText(arr.toString())
        }
    }

    fun deleteProject(projectId: String) {
        val filtered = loadProjects().filterNot { it.id == projectId }
        val arr = JSONArray()
        filtered.forEach { arr.put(projectToJson(it)) }
        runCatching {
            projectsFile().writeText(arr.toString())
        }
    }

    fun saveAutosaveRecovery(project: VideoProject) {
        runCatching {
            recoveryFile().writeText(projectToJson(project.copy(updatedAtMs = System.currentTimeMillis())).toString())
            prefs.edit().putBoolean(KEY_HAS_UNSAVED_RECOVERY, true).apply()
        }
    }

    fun loadAutosaveRecovery(): VideoProject? {
        if (!prefs.getBoolean(KEY_HAS_UNSAVED_RECOVERY, false)) return null
        val file = recoveryFile()
        if (!file.exists()) return null
        return runCatching { projectFromJson(JSONObject(file.readText())) }.getOrNull()
    }

    fun clearAutosaveRecovery() {
        runCatching {
            prefs.edit().putBoolean(KEY_HAS_UNSAVED_RECOVERY, false).apply()
            recoveryFile().delete()
        }
    }

    fun loadExportHistory(): List<ExportHistoryRecord> {
        return runCatching {
            val file = exportHistoryFile()
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ExportHistoryRecord(
                            id = o.optString("id"),
                            projectTitle = o.optString("projectTitle"),
                            resolutionLabel = o.optString("resolutionLabel"),
                            fps = o.optInt("fps", 30),
                            aspectRatioLabel = o.optString("aspectRatioLabel", "16:9"),
                            watermarked = o.optBoolean("watermarked", true),
                            outputUriString = o.optString("outputUriString"),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            exportedAtMs = o.optLong("exportedAtMs", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.exportedAtMs }
        }.getOrDefault(emptyList())
    }

    fun addExportHistoryRecord(record: ExportHistoryRecord) {
        val combined = listOf(record) + loadExportHistory().filterNot { it.id == record.id }
        val arr = JSONArray()
        combined.take(30).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("projectTitle", r.projectTitle)
                    put("resolutionLabel", r.resolutionLabel)
                    put("fps", r.fps)
                    put("aspectRatioLabel", r.aspectRatioLabel)
                    put("watermarked", r.watermarked)
                    put("outputUriString", r.outputUriString)
                    put("sizeBytes", r.sizeBytes)
                    put("exportedAtMs", r.exportedAtMs)
                }
            )
        }
        runCatching {
            exportHistoryFile().writeText(arr.toString())
        }
    }

    companion object {
        private const val PREFS_NAME = "aerovant_video_editor_prefs"
        private const val KEY_HAS_UNSAVED_RECOVERY = "has_unsaved_recovery"
        private const val PROJECTS_FILE = "aerovant_video_projects.json"
        private const val RECOVERY_FILE = "aerovant_video_autosave.json"
        private const val EXPORT_HISTORY_FILE = "aerovant_video_exports.json"

        fun builtInTemplates(): List<VideoTemplatePreset> = listOf(
            VideoTemplatePreset(
                id = "tpl_youtube_vlog",
                name = "YouTube 4K Vlog",
                subtitle = "16:9 widescreen • Warm grade & Fade",
                aspectRatio = AspectRatioPreset.RATIO_16_9,
                vfxPreset = VfxEffectPreset.LENS_FLARE,
                transitionPreset = TransitionPreset.FADE,
                starterTitle = "YouTube Vlog Episode"
            ),
            VideoTemplatePreset(
                id = "tpl_reels_neon",
                name = "Neon Reels 9:16",
                subtitle = "Vertical Shorts • Neon glow & Zoom",
                aspectRatio = AspectRatioPreset.RATIO_9_16,
                vfxPreset = VfxEffectPreset.NEON,
                transitionPreset = TransitionPreset.ZOOM,
                starterTitle = "Neon Viral Reel"
            ),
            VideoTemplatePreset(
                id = "tpl_study_explainer",
                name = "Study Explainer",
                subtitle = "Clean captions + crisp contrast",
                aspectRatio = AspectRatioPreset.RATIO_16_9,
                vfxPreset = VfxEffectPreset.NONE,
                transitionPreset = TransitionPreset.SLIDE,
                starterTitle = "Lecture Breakdown"
            ),
            VideoTemplatePreset(
                id = "tpl_retro_vhs",
                name = "Retro VHS Cut",
                subtitle = "1:1 square • VHS & Film Grain",
                aspectRatio = AspectRatioPreset.RATIO_1_1,
                vfxPreset = VfxEffectPreset.VHS,
                transitionPreset = TransitionPreset.BLUR,
                starterTitle = "Retro Aesthetic Mix"
            )
        )

        fun projectToJson(p: VideoProject): JSONObject = JSONObject().apply {
            put("id", p.id)
            put("title", p.title)
            put("aspectRatio", p.aspectRatio.name)
            put("activeVfx", p.activeVfx.name)
            put("activeTransition", p.activeTransition.name)
            put("snapEnabled", p.snapEnabled)
            put("isDraft", p.isDraft)
            put("updatedAtMs", p.updatedAtMs)
            put("clips", JSONArray().apply {
                p.clips.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("title", c.title)
                        put("trackType", c.trackType.name)
                        put("mediaUriString", c.mediaUriString)
                        put("startMs", c.startMs)
                        put("durationMs", c.durationMs)
                        put("trimStartMs", c.trimStartMs)
                        put("trimEndMs", c.trimEndMs)
                        put("speed", c.speed.toDouble())
                        put("reversed", c.reversed)
                        put("rotationDeg", c.rotationDeg)
                        put("zoomScale", c.zoomScale.toDouble())
                        put("textContent", c.textContent)
                        put("stickerEmoji", c.stickerEmoji)
                        put("vfxPreset", c.vfxPreset.name)
                        put("transitionAfter", c.transitionAfter.name)
                    })
                }
            })
            put("subtitles", JSONArray().apply {
                p.subtitles.forEach { s ->
                    put(JSONObject().apply {
                        put("id", s.id)
                        put("startMs", s.startMs)
                        put("endMs", s.endMs)
                        put("text", s.text)
                    })
                }
            })
            put("colorGrade", JSONObject().apply {
                put("shadows", p.colorGrade.shadows.toDouble())
                put("midtones", p.colorGrade.midtones.toDouble())
                put("highlights", p.colorGrade.highlights.toDouble())
                put("brightness", p.colorGrade.brightness.toDouble())
                put("contrast", p.colorGrade.contrast.toDouble())
                put("saturation", p.colorGrade.saturation.toDouble())
                put("temperature", p.colorGrade.temperature.toDouble())
                put("vignette", p.colorGrade.vignette.toDouble())
                put("chromaKeyEnabled", p.colorGrade.chromaKeyEnabled)
                put("chromaTolerance", p.colorGrade.chromaTolerance.toDouble())
            })
            put("audioSettings", JSONObject().apply {
                put("masterVolume", p.audioSettings.masterVolume.toDouble())
                put("musicVolume", p.audioSettings.musicVolume.toDouble())
                put("voiceoverVolume", p.audioSettings.voiceoverVolume.toDouble())
                put("fadeInMs", p.audioSettings.fadeInMs)
                put("fadeOutMs", p.audioSettings.fadeOutMs)
                put("muted", p.audioSettings.muted)
                put("duckingEnabled", p.audioSettings.duckingEnabled)
            })
        }

        fun projectFromJson(o: JSONObject): VideoProject {
            val clipsArr = o.optJSONArray("clips") ?: JSONArray()
            val clips = buildList {
                for (i in 0 until clipsArr.length()) {
                    val c = clipsArr.getJSONObject(i)
                    add(
                        TimelineClip(
                            id = c.optString("id"),
                            title = c.optString("title", "Clip"),
                            trackType = runCatching { TrackType.valueOf(c.optString("trackType")) }.getOrDefault(TrackType.VIDEO),
                            mediaUriString = c.optString("mediaUriString"),
                            startMs = c.optLong("startMs", 0L),
                            durationMs = c.optLong("durationMs", 5000L),
                            trimStartMs = c.optLong("trimStartMs", 0L),
                            trimEndMs = c.optLong("trimEndMs", 5000L),
                            speed = c.optDouble("speed", 1.0).toFloat(),
                            reversed = c.optBoolean("reversed", false),
                            rotationDeg = c.optInt("rotationDeg", 0),
                            zoomScale = c.optDouble("zoomScale", 1.0).toFloat(),
                            textContent = c.optString("textContent"),
                            stickerEmoji = c.optString("stickerEmoji"),
                            vfxPreset = runCatching { VfxEffectPreset.valueOf(c.optString("vfxPreset")) }.getOrDefault(VfxEffectPreset.NONE),
                            transitionAfter = runCatching { TransitionPreset.valueOf(c.optString("transitionAfter")) }.getOrDefault(TransitionPreset.FADE)
                        )
                    )
                }
            }
            val subArr = o.optJSONArray("subtitles") ?: JSONArray()
            val subs = buildList {
                for (i in 0 until subArr.length()) {
                    val s = subArr.getJSONObject(i)
                    add(
                        SubtitleCue(
                            id = s.optString("id"),
                            startMs = s.optLong("startMs", 0L),
                            endMs = s.optLong("endMs", 2000L),
                            text = s.optString("text")
                        )
                    )
                }
            }
            val cg = o.optJSONObject("colorGrade") ?: JSONObject()
            val aud = o.optJSONObject("audioSettings") ?: JSONObject()
            return VideoProject(
                id = o.optString("id"),
                title = o.optString("title", "Untitled Project"),
                aspectRatio = runCatching { AspectRatioPreset.valueOf(o.optString("aspectRatio")) }.getOrDefault(AspectRatioPreset.RATIO_16_9),
                clips = clips,
                subtitles = subs,
                colorGrade = ColorGradeSettings(
                    shadows = cg.optDouble("shadows", 0.0).toFloat(),
                    midtones = cg.optDouble("midtones", 0.0).toFloat(),
                    highlights = cg.optDouble("highlights", 0.0).toFloat(),
                    brightness = cg.optDouble("brightness", 0.0).toFloat(),
                    contrast = cg.optDouble("contrast", 1.0).toFloat(),
                    saturation = cg.optDouble("saturation", 1.0).toFloat(),
                    temperature = cg.optDouble("temperature", 0.0).toFloat(),
                    vignette = cg.optDouble("vignette", 0.15).toFloat(),
                    chromaKeyEnabled = cg.optBoolean("chromaKeyEnabled", false),
                    chromaTolerance = cg.optDouble("chromaTolerance", 0.28).toFloat()
                ),
                audioSettings = AudioTrackSettings(
                    masterVolume = aud.optDouble("masterVolume", 1.0).toFloat(),
                    musicVolume = aud.optDouble("musicVolume", 0.7).toFloat(),
                    voiceoverVolume = aud.optDouble("voiceoverVolume", 1.0).toFloat(),
                    fadeInMs = aud.optLong("fadeInMs", 350L),
                    fadeOutMs = aud.optLong("fadeOutMs", 500L),
                    muted = aud.optBoolean("muted", false),
                    duckingEnabled = aud.optBoolean("duckingEnabled", true)
                ),
                activeVfx = runCatching { VfxEffectPreset.valueOf(o.optString("activeVfx")) }.getOrDefault(VfxEffectPreset.NONE),
                activeTransition = runCatching { TransitionPreset.valueOf(o.optString("activeTransition")) }.getOrDefault(TransitionPreset.FADE),
                snapEnabled = o.optBoolean("snapEnabled", true),
                isDraft = o.optBoolean("isDraft", true),
                updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis())
            )
        }
    }
}
