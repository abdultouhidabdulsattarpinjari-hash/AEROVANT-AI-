package com.example.videoeditor

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import kotlin.coroutines.coroutineContext
import kotlin.math.cos
import kotlin.math.sin

object VideoEditorMediaEngine {

    private const val TIMEOUT_US = 12_000L

    fun probeHardwareCapabilities(): HardwareVideoCapability {
        return runCatching {
            val list = MediaCodecList(MediaCodecList.REGULAR_CODECS)
            var maxW = 1920
            var maxH = 1080
            var maxFps = 60
            var foundAvc = false

            for (info in list.codecInfos) {
                if (!info.isEncoder) continue
                val caps = runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC) }.getOrNull()
                    ?: continue
                foundAvc = true
                val videoCaps = caps.videoCapabilities ?: continue
                maxW = maxOf(maxW, videoCaps.supportedWidths.upper)
                maxH = maxOf(maxH, videoCaps.supportedHeights.upper)
                maxFps = maxOf(maxFps, videoCaps.supportedFrameRates.upper)
            }

            HardwareVideoCapability(
                maxSupportedWidth = maxW,
                maxSupportedHeight = maxH,
                maxSupportedFps = maxFps.coerceIn(24, 60),
                supports2K = maxW >= 2560 || maxH >= 1440,
                supports4K = maxW >= 3840 || maxH >= 2160,
                codecSummary = if (foundAvc) "Hardware H.264/AVC (${maxW}x$maxH @ ${maxFps.coerceAtMost(60)}fps max)" else "Standard H.264 Fallback"
            )
        }.getOrElse {
            HardwareVideoCapability(
                maxSupportedWidth = 1920,
                maxSupportedHeight = 1080,
                maxSupportedFps = 60,
                supports2K = false,
                supports4K = false,
                codecSummary = "Standard 1080p H.264 Profile"
            )
        }
    }

    fun resolveDimensions(resolution: ExportResolution, aspectRatio: AspectRatioPreset): Pair<Int, Int> {
        val targetLong = resolution.longEdge
        val (wRaw, hRaw) = when (aspectRatio) {
            AspectRatioPreset.RATIO_16_9 -> targetLong to (targetLong * 9 / 16)
            AspectRatioPreset.RATIO_9_16 -> (targetLong * 9 / 16) to targetLong
            AspectRatioPreset.RATIO_1_1 -> resolution.shortEdge to resolution.shortEdge
            AspectRatioPreset.RATIO_4_5 -> (resolution.shortEdge * 4 / 5) to resolution.shortEdge
        }
        val w = ((wRaw.coerceIn(320, 3840)) / 16) * 16
        val h = ((hRaw.coerceIn(320, 3840)) / 16) * 16
        return w to h
    }

    fun estimateOutputBytes(durationMs: Long, config: ExportConfig): Long {
        val seconds = (durationMs.coerceAtLeast(1000L) / 1000.0)
        val resScale = when (config.resolution) {
            ExportResolution.P480 -> 0.45
            ExportResolution.P720 -> 0.72
            ExportResolution.P1080 -> 1.0
            ExportResolution.K2 -> 1.65
            ExportResolution.K4 -> 2.4
        }
        val fpsScale = (config.fps.coerceIn(24, 60) / 30.0)
        val totalBps = (config.bitrateTier.bps * resScale * fpsScale) + 128_000.0
        return ((totalBps / 8.0) * seconds).toLong().coerceAtLeast(256_000L)
    }

    fun formatReadableSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f MB", mb.coerceAtLeast(0.1))
        }
    }

    fun formatTimecode(ms: Long): String {
        val totalSec = (ms.coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSec / 60
        val secs = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun subtitlesToSrt(cues: List<SubtitleCue>): String {
        if (cues.isEmpty()) return ""
        return cues.sortedBy { it.startMs }.mapIndexed { index, cue ->
            "${index + 1}\n${formatSrtTimestamp(cue.startMs)} --> ${formatSrtTimestamp(cue.endMs)}\n${cue.text.trim()}\n"
        }.joinToString("\n").trim()
    }

    fun parseSrt(rawSrt: String): List<SubtitleCue> {
        val blocks = rawSrt.replace("\r\n", "\n").trim().split(Regex("\n\\s*\n"))
        val result = mutableListOf<SubtitleCue>()
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val arrowLineIdx = lines.indexOfFirst { it.contains("-->") }
            if (arrowLineIdx < 0) continue
            val parts = lines[arrowLineIdx].split("-->").map { it.trim() }
            if (parts.size != 2) continue
            val startMs = parseSrtTimestamp(parts[0]) ?: continue
            val endMs = parseSrtTimestamp(parts[1]) ?: continue
            val text = lines.drop(arrowLineIdx + 1).joinToString(" ").trim()
            if (text.isNotBlank()) {
                result.add(SubtitleCue(startMs = startMs, endMs = maxOf(endMs, startMs + 500L), text = text))
            }
        }
        return result
    }

    private fun formatSrtTimestamp(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val mins = (clamped % 3_600_000L) / 60_000L
        val secs = (clamped % 60_000L) / 1000L
        val millis = clamped % 1000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hours, mins, secs, millis)
    }

    private fun parseSrtTimestamp(value: String): Long? {
        val clean = value.replace('.', ',')
        val match = Regex("^(\\d{1,2}):(\\d{2}):(\\d{2}),(\\d{1,3})$").find(clean) ?: return null
        val h = match.groupValues[1].toLongOrNull() ?: return null
        val m = match.groupValues[2].toLongOrNull() ?: return null
        val s = match.groupValues[3].toLongOrNull() ?: return null
        val ms = match.groupValues[4].padEnd(3, '0').take(3).toLongOrNull() ?: return null
        return ((h * 3600L) + (m * 60L) + s) * 1000L + ms
    }

    fun buildColorFilter(grade: ColorGradeSettings): ColorMatrixColorFilter {
        val sat = ColorMatrix().apply { setSaturation(grade.saturation.coerceIn(0f, 2f)) }
        val contrast = grade.contrast.coerceIn(0.5f, 1.8f)
        val translate = (-0.5f * contrast + 0.5f) * 255f + (grade.brightness * 90f) + (grade.midtones * 45f)
        val warmShift = grade.temperature * 28f
        val matrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate + warmShift,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate - warmShift,
                0f, 0f, 0f, 1f, 0f
            )
        )
        matrix.preConcat(sat)
        return ColorMatrixColorFilter(matrix)
    }

    suspend fun exportProjectMp4(
        context: Context,
        project: VideoProject,
        config: ExportConfig,
        applyWatermark: Boolean,
        onProgress: (Float, String) -> Unit
    ): Result<ExportHistoryRecord> = withContext(Dispatchers.Default) {
        val totalDurationMs = project.totalDurationMs().coerceIn(3000L, 45_000L)
        val fps = config.fps.coerceIn(24, 60)
        val (requestedW, requestedH) = resolveDimensions(config.resolution, config.aspectRatio)
        val (safeW, safeH) = if (requestedW > 1920 || requestedH > 1920) {
            val caps = probeHardwareCapabilities()
            if ((requestedW <= caps.maxSupportedWidth && requestedH <= caps.maxSupportedHeight)) {
                requestedW to requestedH
            } else {
                resolveDimensions(ExportResolution.P1080, config.aspectRatio)
            }
        } else {
            requestedW to requestedH
        }

        val cacheDir = File(context.cacheDir, "video_editor_exports").apply { mkdirs() }
        val tempFile = File(cacheDir, "aerovant_cut_${System.currentTimeMillis()}.mp4")

        val loadedBitmaps = loadClipBitmaps(context, project, safeW, safeH)

        return@withContext runCatching {
            onProgress(0.05f, "Configuring H.264 encoder (${safeW}x$safeH @ ${fps}fps)...")
            encodeTimelineCanvasToMp4(
                outputFile = tempFile,
                project = project,
                clipBitmaps = loadedBitmaps,
                width = safeW,
                height = safeH,
                durationMs = totalDurationMs,
                fps = fps,
                bitrate = config.bitrateTier.bps,
                applyWatermark = applyWatermark,
                onProgress = { pct -> onProgress(0.08f + pct * 0.84f, "Rendering frame ${(pct * 100).toInt()}%...") }
            )

            onProgress(0.95f, "Saving video to device Gallery...")
            val savedUri = saveMp4ToMediaStore(context, tempFile, project.title)
            val sizeBytes = tempFile.length()
            tempFile.delete()
            loadedBitmaps.values.forEach { if (!it.isRecycled) it.recycle() }

            ExportHistoryRecord(
                id = "exp_${System.currentTimeMillis()}",
                projectTitle = project.title,
                resolutionLabel = config.resolution.label,
                fps = fps,
                aspectRatioLabel = config.aspectRatio.label,
                watermarked = applyWatermark,
                outputUriString = savedUri.toString(),
                sizeBytes = sizeBytes,
                exportedAtMs = System.currentTimeMillis()
            )
        }.onFailure {
            tempFile.delete()
            loadedBitmaps.values.forEach { bmp -> if (!bmp.isRecycled) bmp.recycle() }
        }
    }

    private fun loadClipBitmaps(
        context: Context,
        project: VideoProject,
        targetW: Int,
        targetH: Int
    ): Map<String, Bitmap> {
        val map = mutableMapOf<String, Bitmap>()
        for (clip in project.clips) {
            if (clip.mediaUriString.isBlank()) continue
            val uri = runCatching { Uri.parse(clip.mediaUriString) }.getOrNull() ?: continue
            val bmp = when (clip.trackType) {
                TrackType.VIDEO -> {
                    val mmr = MediaMetadataRetriever()
                    try {
                        mmr.setDataSource(context, uri)
                        mmr.getFrameAtTime(clip.trimStartMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    } catch (_: Throwable) {
                        null
                    } finally {
                        runCatching { mmr.release() }
                    }
                }
                TrackType.IMAGE, TrackType.OVERLAY -> {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            BitmapFactory.decodeStream(stream)
                        }
                    }.getOrNull()
                }
                else -> null
            }
            if (bmp != null) {
                map[clip.id] = Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
                if (!bmp.isRecycled && bmp != map[clip.id]) bmp.recycle()
            }
        }
        return map
    }

    private suspend fun encodeTimelineCanvasToMp4(
        outputFile: File,
        project: VideoProject,
        clipBitmaps: Map<String, Bitmap>,
        width: Int,
        height: Int,
        durationMs: Long,
        fps: Int,
        bitrate: Int,
        applyWatermark: Boolean,
        onProgress: (Float) -> Unit
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val inputSurface = encoder.createInputSurface()
        encoder.start()

        val muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var trackIndex = -1
        var muxerStarted = false
        val bufferInfo = MediaCodec.BufferInfo()

        val totalFrames = ((durationMs / 1000f) * fps).toInt().coerceAtLeast(fps * 2)
        val colorFilter = buildColorFilter(project.colorGrade)
        val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            this.colorFilter = colorFilter
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (height * 0.048f).coerceIn(28f, 96f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            setShadowLayer(8f, 0f, 3f, Color.BLACK)
        }
        val subtitleBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(175, 10, 14, 30)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (height * 0.036f).coerceIn(22f, 70f)
            textAlign = Paint.Align.CENTER
        }
        val watermarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(190, 224, 242, 254)
            textSize = (height * 0.026f).coerceIn(18f, 44f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
            setShadowLayer(4f, 0f, 2f, Color.BLACK)
        }

        fun drainEncoder(endOfStream: Boolean) {
            if (endOfStream) encoder.signalEndOfInputStream()
            while (true) {
                val outIndex = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                if (outIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    if (!endOfStream) break
                } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    trackIndex = muxer.addTrack(encoder.outputFormat)
                    muxer.start()
                    muxerStarted = true
                } else if (outIndex >= 0) {
                    val encodedData = encoder.getOutputBuffer(outIndex) ?: break
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                        bufferInfo.size = 0
                    }
                    if (bufferInfo.size > 0 && muxerStarted) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }

        try {
            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val progress = frameIdx.toFloat() / totalFrames.toFloat()
                val timeMs = (progress * durationMs).toLong()

                val canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    inputSurface.lockHardwareCanvas()
                } else {
                    inputSurface.lockCanvas(null)
                }

                try {
                    drawFrameToCanvas(
                        canvas = canvas,
                        width = width,
                        height = height,
                        timeMs = timeMs,
                        progress = progress,
                        project = project,
                        clipBitmaps = clipBitmaps,
                        bmpPaint = bmpPaint,
                        textPaint = textPaint,
                        subtitleBgPaint = subtitleBgPaint,
                        subtitlePaint = subtitlePaint,
                        watermarkPaint = watermarkPaint,
                        applyWatermark = applyWatermark
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                drainEncoder(endOfStream = false)
                if (frameIdx % 4 == 0) onProgress(progress)
            }
            drainEncoder(endOfStream = true)
            onProgress(1f)
        } finally {
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface.release() }
            if (muxerStarted) {
                runCatching { muxer.stop() }
            }
            runCatching { muxer.release() }
        }
    }

    private fun drawFrameToCanvas(
        canvas: Canvas,
        width: Int,
        height: Int,
        timeMs: Long,
        progress: Float,
        project: VideoProject,
        clipBitmaps: Map<String, Bitmap>,
        bmpPaint: Paint,
        textPaint: Paint,
        subtitleBgPaint: Paint,
        subtitlePaint: Paint,
        watermarkPaint: Paint,
        applyWatermark: Boolean
    ) {
        val activeVisual = project.clips.firstOrNull {
            (it.trackType == TrackType.VIDEO || it.trackType == TrackType.IMAGE) &&
                timeMs >= it.startMs && timeMs <= it.startMs + it.durationMs
        } ?: project.clips.firstOrNull { it.trackType == TrackType.VIDEO || it.trackType == TrackType.IMAGE }

        val bmp = activeVisual?.let { clipBitmaps[it.id] }
        if (bmp != null && !bmp.isRecycled) {
            canvas.save()
            val scale = (activeVisual.zoomScale + (if (project.activeVfx == VfxEffectPreset.SMOOTH_ZOOM) progress * 0.14f else 0f)).coerceIn(0.6f, 2.5f)
            canvas.translate(width / 2f, height / 2f)
            canvas.rotate(activeVisual.rotationDeg.toFloat())
            canvas.scale(scale, scale)
            canvas.translate(-width / 2f, -height / 2f)
            canvas.drawBitmap(bmp, 0f, 0f, bmpPaint)
            canvas.restore()
        } else {
            val bgPaint = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(Color.rgb(12, 16, 42), Color.rgb(34, 24, 78), Color.rgb(10, 62, 92)),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
        }

        // Apply 2D Canvas VFX overlays
        draw2DVfxOverlay(canvas, width, height, progress, project.activeVfx)

        // Vignette
        if (project.colorGrade.vignette > 0.02f) {
            val vigAlpha = (project.colorGrade.vignette * 190).toInt().coerceIn(0, 220)
            val vigPaint = Paint().apply {
                shader = RadialGradient(
                    width / 2f, height / 2f, maxOf(width, height) * 0.7f,
                    Color.TRANSPARENT, Color.argb(vigAlpha, 0, 0, 0),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vigPaint)
        }

        // Active text & sticker tracks
        project.clips.filter { timeMs >= it.startMs && timeMs <= it.startMs + it.durationMs }.forEach { clip ->
            if (clip.trackType == TrackType.TEXT && clip.textContent.isNotBlank()) {
                canvas.drawText(clip.textContent, width / 2f, height * 0.45f, textPaint)
            } else if (clip.trackType == TrackType.STICKER && clip.stickerEmoji.isNotBlank()) {
                canvas.drawText(clip.stickerEmoji, width * 0.82f, height * 0.24f, textPaint)
            }
        }

        // Active subtitles
        val activeSub = project.subtitles.firstOrNull { timeMs >= it.startMs && timeMs <= it.endMs }
        if (activeSub != null && activeSub.text.isNotBlank()) {
            val subY = height * 0.86f
            val boxW = width * 0.78f
            val boxH = subtitlePaint.textSize * 2.1f
            canvas.drawRoundRect(
                RectF((width - boxW) / 2f, subY - boxH * 0.7f, (width + boxW) / 2f, subY + boxH * 0.35f),
                14f, 14f, subtitleBgPaint
            )
            canvas.drawText(activeSub.text, width / 2f, subY, subtitlePaint)
        }

        if (applyWatermark) {
            canvas.drawText("AEROVANT AI", width - 28f, 44f, watermarkPaint)
        }
    }

    private fun draw2DVfxOverlay(
        canvas: Canvas,
        width: Int,
        height: Int,
        progress: Float,
        vfx: VfxEffectPreset
    ) {
        when (vfx) {
            VfxEffectPreset.NEON -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 6f
                    color = Color.argb(180, 0, 229, 255)
                }
                val radius = minOf(width, height) * (0.24f + 0.04f * sin(progress * 6.28f))
                canvas.drawCircle(width / 2f, height / 2f, radius, p)
            }
            VfxEffectPreset.RAIN, VfxEffectPreset.SNOW -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(165, 224, 242, 254)
                    strokeWidth = if (vfx == VfxEffectPreset.RAIN) 2.5f else 5f
                }
                for (i in 0 until 26) {
                    val x = ((i * 73 + (progress * 180)) % width)
                    val y = ((i * 119 + (progress * height * 1.4f)) % height)
                    if (vfx == VfxEffectPreset.RAIN) {
                        canvas.drawLine(x, y, x - 12f, y + 28f, p)
                    } else {
                        canvas.drawCircle(x, y, 4f, p)
                    }
                }
            }
            VfxEffectPreset.FIRE, VfxEffectPreset.LIGHT_LEAKS, VfxEffectPreset.FILM_BURN -> {
                val glow = Paint().apply {
                    shader = RadialGradient(
                        width * (0.2f + 0.6f * cos(progress * 3.14f)),
                        height * 0.85f,
                        maxOf(width, height) * 0.55f,
                        Color.argb(125, 255, 115, 29),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glow)
            }
            VfxEffectPreset.VHS, VfxEffectPreset.GLITCH, VfxEffectPreset.RGB_SPLIT -> {
                val linePaint = Paint().apply { color = Color.argb(65, 255, 0, 180) }
                for (y in 0 until height step 18) {
                    canvas.drawRect(0f, y.toFloat(), width.toFloat(), y + 2f, linePaint)
                }
            }
            VfxEffectPreset.LENS_FLARE, VfxEffectPreset.GLOW -> {
                val flare = Paint().apply {
                    shader = RadialGradient(
                        width * 0.78f, height * 0.22f, maxOf(width, height) * 0.35f,
                        Color.argb(130, 168, 85, 247), Color.TRANSPARENT, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), flare)
            }
            else -> Unit
        }
    }

    private fun saveMp4ToMediaStore(context: Context, sourceFile: File, projectTitle: String): Uri {
        val safeName = projectTitle.trim().replace(Regex("[^a-zA-Z0-9]+"), "_").trim('_').ifBlank { "aerovant_cut" }
        val fileName = "${safeName}_${System.currentTimeMillis()}.mp4"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/AerovantEditor")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Unable to create MediaStore video entry.")
        resolver.openOutputStream(uri)?.use { out ->
            sourceFile.inputStream().use { input -> input.copyTo(out) }
        } ?: throw IllegalStateException("Failed to write exported MP4 stream.")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        return uri
    }
}
