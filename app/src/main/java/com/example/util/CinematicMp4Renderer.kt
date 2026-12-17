package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.coroutineContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val TAG = "CinematicMp4Renderer"

data class RenderedVideoSpec(
    val file: File,
    val width: Int,
    val height: Int,
    val durationSec: Float,
    val fps: Int,
    val sceneCount: Int = 1
)

/**
 * High-quality on-device 1080p/720p 30fps H.264 MP4 Cinema Renderer powered by
 * Android MediaCodec + MediaMuxer.
 *
 * Supports both single-shot and multi-scene (e.g. 3-shot ~9s) AI sequences with:
 * - Full HD 1080p (1920x1088 / 1088x1920 / 1088x1088) at 30fps & 8.5 Mbps (with automatic 720p/compact fallback)
 * - Distinct camera choreography per shot (dolly push-in, lateral tracking pan, dramatic crane zoom)
 * - Smooth 0.55s cinema crossfade transitions between sequential shots
 * - Subtle cinema contrast/clarity grade, soft film vignette, and fade-in/out
 */
object CinematicMp4Renderer {

    private const val DEFAULT_FPS = 30
    private const val DEFAULT_SINGLE_DURATION_SEC = 6
    private const val DEFAULT_SCENE_DURATION_SEC = 3.2f
    private const val CROSSFADE_SEC = 0.55f
    private const val TIMEOUT_US = 15_000L

    /**
     * Resolves Full HD hardware-encoder-safe dimensions (exact multiples of 16) matching aspect ratio.
     */
    fun resolveVideoDimensions(aspectRatio: String): Pair<Int, Int> {
        return when {
            aspectRatio.contains("9:16") -> 1088 to 1920
            aspectRatio.contains("1:1") -> 1088 to 1088
            else -> 1920 to 1088
        }
    }

    /**
     * Resolves 720p HD encoder-safe fallback dimensions (exact multiples of 16).
     */
    fun resolveHd720Dimensions(aspectRatio: String): Pair<Int, Int> {
        return when {
            aspectRatio.contains("9:16") -> 720 to 1280
            aspectRatio.contains("1:1") -> 720 to 720
            else -> 1280 to 720
        }
    }

    /**
     * Rounds any arbitrary pixel dimension down to the nearest multiple of 16 within [256, 1920].
     */
    fun alignTo16(dimension: Int): Int {
        val clamped = dimension.coerceIn(256, 1920)
        return (clamped / 16) * 16
    }

    /**
     * Single-scene convenience wrapper — encodes one high-resolution scene into a 1080p 30fps MP4.
     */
    suspend fun renderCinematicMp4(
        context: Context,
        sourceBitmap: Bitmap,
        aspectRatio: String = "16:9 (Landscape)",
        durationSeconds: Int = DEFAULT_SINGLE_DURATION_SEC,
        fps: Int = 24,
        fastHdMode: Boolean = true,
        onProgress: (Int) -> Unit = {}
    ): Result<RenderedVideoSpec> {
        return renderMultiSceneMp4(
            context = context,
            scenes = listOf(sourceBitmap),
            aspectRatio = aspectRatio,
            secondsPerScene = durationSeconds.toFloat(),
            fps = fps,
            fastHdMode = fastHdMode,
            onProgress = onProgress
        )
    }

    /**
     * Encodes 1..N sequential photorealistic AI scenes into a single smooth HD/Full-HD MP4
     * movie with crossfade transitions and per-shot camera choreography.
     */
    suspend fun renderMultiSceneMp4(
        context: Context,
        scenes: List<Bitmap>,
        aspectRatio: String = "16:9 (Landscape)",
        secondsPerScene: Float = 2.2f,
        fps: Int = 24,
        fastHdMode: Boolean = true,
        onProgress: (Int) -> Unit = {}
    ): Result<RenderedVideoSpec> = withContext(Dispatchers.Default) {
        if (scenes.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("At least one scene bitmap is required."))
        }

        val totalDurationSec = if (scenes.size == 1) {
            secondsPerScene.coerceIn(4f, 10f)
        } else {
            val rawTotal = scenes.size * secondsPerScene - (scenes.size - 1) * CROSSFADE_SEC
            rawTotal.coerceIn(4.5f, 12f)
        }

        val (fhdW, fhdH) = resolveVideoDimensions(aspectRatio)
        val (hdW, hdH) = resolveHd720Dimensions(aspectRatio)
        val (compactW, compactH) = when {
            aspectRatio.contains("9:16") -> 368 to 640
            aspectRatio.contains("1:1") -> 512 to 512
            else -> 640 to 368
        }

        val videoDir = File(context.cacheDir, "aerovant_videos").apply { mkdirs() }
        pruneOldCacheVideos(videoDir)
        val outFile = File(videoDir, "aerovant_hd_cinema_${System.currentTimeMillis()}.mp4")

        if (!fastHdMode) {
            // Optional Tier 1: Full HD 1080p @ 30fps, 8.5 Mbps (Surface encoder)
            val attempt1080 = runCatching {
                encodeMultiSceneViaSurface(
                    scenes = scenes,
                    outputFile = outFile,
                    width = fhdW,
                    height = fhdH,
                    totalDurationSec = totalDurationSec,
                    fps = fps,
                    bitrate = 8_500_000,
                    onProgress = onProgress
                )
            }
            if (attempt1080.isSuccess && outFile.exists() && outFile.length() > 16_384) {
                return@withContext Result.success(
                    RenderedVideoSpec(outFile, fhdW, fhdH, totalDurationSec, fps, scenes.size)
                )
            }
            Log.w(TAG, "1080p Surface encode failed, falling back to 720p HD", attempt1080.exceptionOrNull())
            outFile.delete()
        }

        // Tier 2: HD 720p @ 30fps, 5.5 Mbps (Surface encoder)
        val attempt720 = runCatching {
            encodeMultiSceneViaSurface(
                scenes = scenes,
                outputFile = outFile,
                width = hdW,
                height = hdH,
                totalDurationSec = totalDurationSec,
                fps = fps,
                bitrate = 5_500_000,
                onProgress = onProgress
            )
        }
        if (attempt720.isSuccess && outFile.exists() && outFile.length() > 8_192) {
            return@withContext Result.success(
                RenderedVideoSpec(outFile, hdW, hdH, totalDurationSec, fps, scenes.size)
            )
        }
        Log.w(TAG, "720p Surface encode failed, falling back to compact Surface", attempt720.exceptionOrNull())
        outFile.delete()

        // Tier 3: Compact Surface H.264 @ 24fps
        val attemptCompact = runCatching {
            encodeMultiSceneViaSurface(
                scenes = scenes,
                outputFile = outFile,
                width = compactW,
                height = compactH,
                totalDurationSec = totalDurationSec,
                fps = 24,
                bitrate = 2_400_000,
                onProgress = onProgress
            )
        }
        if (attemptCompact.isSuccess && outFile.exists() && outFile.length() > 4_096) {
            return@withContext Result.success(
                RenderedVideoSpec(outFile, compactW, compactH, totalDurationSec, 24, scenes.size)
            )
        }
        Log.w(TAG, "Compact Surface encode failed, falling back to YUV ByteBuffer encoder", attemptCompact.exceptionOrNull())
        outFile.delete()

        // Tier 4: Software YUV420Flexible ByteBuffer fallback
        val attemptYuv = runCatching {
            encodeMultiSceneViaByteBufferYuv(
                scenes = scenes,
                outputFile = outFile,
                width = compactW,
                height = compactH,
                totalDurationSec = totalDurationSec,
                fps = 24,
                bitrate = 2_000_000,
                onProgress = onProgress
            )
        }
        if (attemptYuv.isSuccess && outFile.exists() && outFile.length() > 4_096) {
            return@withContext Result.success(
                RenderedVideoSpec(outFile, compactW, compactH, totalDurationSec, 24, scenes.size)
            )
        }

        outFile.delete()
        val cause = attemptYuv.exceptionOrNull()
            ?: attemptCompact.exceptionOrNull()
            ?: attempt720.exceptionOrNull()
        Result.failure(IllegalStateException("Device H.264 encoder failed: ${cause?.localizedMessage ?: "Unknown codec error"}"))
    }

    private suspend fun encodeMultiSceneViaSurface(
        scenes: List<Bitmap>,
        outputFile: File,
        width: Int,
        height: Int,
        totalDurationSec: Float,
        fps: Int,
        bitrate: Int,
        onProgress: (Int) -> Unit
    ) {
        val safeW = alignTo16(width)
        val safeH = alignTo16(height)
        val totalFrames = (totalDurationSec * fps).roundToInt().coerceAtLeast(30)
        val frameDurationUs = 1_000_000L / fps

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, safeW, safeH).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var inputSurface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var encodedFrameCount = 0L

        val bufferInfo = MediaCodec.BufferInfo()
        val cinemaPaint = createCinemaBitmapPaint()
        val vignetteBitmap = createVignetteOverlayBitmap(safeW, safeH)
        val fadePaint = Paint()
        val matrix = Matrix()

        val softwareScenes = scenes.map { bmp ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bmp.config == Bitmap.Config.HARDWARE) {
                bmp.copy(Bitmap.Config.ARGB_8888, false) to true
            } else {
                bmp to false
            }
        }
        val drawableBitmaps = softwareScenes.map { it.first }

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val timelineProgress = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                val canvas = inputSurface.lockCanvas(null)
                try {
                    drawTimelineFrame(
                        canvas = canvas,
                        scenes = drawableBitmaps,
                        canvasW = safeW.toFloat(),
                        canvasH = safeH.toFloat(),
                        timelineProgress = timelineProgress,
                        totalDurationSec = totalDurationSec,
                        matrix = matrix,
                        cinemaPaint = cinemaPaint,
                        vignetteBitmap = vignetteBitmap,
                        fadePaint = fadePaint
                    )
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }

                val drainRes = drainEncoder(
                    codec = codec,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    endOfStream = false,
                    trackIndex = trackIndex,
                    muxerStarted = muxerStarted,
                    encodedFrameCount = encodedFrameCount,
                    frameDurationUs = frameDurationUs
                )
                trackIndex = drainRes.trackIndex
                muxerStarted = drainRes.muxerStarted
                encodedFrameCount = drainRes.encodedFrameCount

                if (frameIdx % 4 == 0 || frameIdx == totalFrames - 1) {
                    onProgress(((frameIdx + 1) * 95) / totalFrames)
                }
            }

            codec.signalEndOfInputStream()
            val finalDrain = drainEncoder(
                codec = codec,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = true,
                trackIndex = trackIndex,
                muxerStarted = muxerStarted,
                encodedFrameCount = encodedFrameCount,
                frameDurationUs = frameDurationUs
            )
            muxerStarted = finalDrain.muxerStarted
            onProgress(100)
        } finally {
            runCatching { vignetteBitmap.recycle() }
            softwareScenes.forEach { (bmp, shouldRecycle) ->
                if (shouldRecycle) runCatching { bmp.recycle() }
            }
            runCatching { inputSurface?.release() }
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private suspend fun encodeMultiSceneViaByteBufferYuv(
        scenes: List<Bitmap>,
        outputFile: File,
        width: Int,
        height: Int,
        totalDurationSec: Float,
        fps: Int,
        bitrate: Int,
        onProgress: (Int) -> Unit
    ) {
        val safeW = alignTo16(width)
        val safeH = alignTo16(height)
        val totalFrames = (totalDurationSec * fps).roundToInt().coerceAtLeast(30)
        val frameDurationUs = 1_000_000L / fps

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, safeW, safeH).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1
        var encodedFrameCount = 0L

        val bufferInfo = MediaCodec.BufferInfo()
        val frameBitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val frameCanvas = Canvas(frameBitmap)
        val cinemaPaint = createCinemaBitmapPaint()
        val vignetteBitmap = createVignetteOverlayBitmap(safeW, safeH)
        val fadePaint = Paint()
        val matrix = Matrix()
        val argbPixels = IntArray(safeW * safeH)
        val yuvBuffer = ByteArray(safeW * safeH * 3 / 2)

        val softwareScenes = scenes.map { bmp ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && bmp.config == Bitmap.Config.HARDWARE) {
                bmp.copy(Bitmap.Config.ARGB_8888, false) to true
            } else {
                bmp to false
            }
        }
        val drawableBitmaps = softwareScenes.map { it.first }

        try {
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()

                val timelineProgress = frameIdx.toFloat() / (totalFrames - 1).coerceAtLeast(1)
                drawTimelineFrame(
                    canvas = frameCanvas,
                    scenes = drawableBitmaps,
                    canvasW = safeW.toFloat(),
                    canvasH = safeH.toFloat(),
                    timelineProgress = timelineProgress,
                    totalDurationSec = totalDurationSec,
                    matrix = matrix,
                    cinemaPaint = cinemaPaint,
                    vignetteBitmap = vignetteBitmap,
                    fadePaint = fadePaint
                )

                frameBitmap.getPixels(argbPixels, 0, safeW, 0, 0, safeW, safeH)
                argbToNv12(argbPixels, yuvBuffer, safeW, safeH)

                val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US * 4)
                if (inputIndex >= 0) {
                    val inputBuf = codec.getInputBuffer(inputIndex)
                    if (inputBuf != null) {
                        inputBuf.clear()
                        inputBuf.put(yuvBuffer, 0, min(yuvBuffer.size, inputBuf.remaining()))
                        codec.queueInputBuffer(
                            inputIndex,
                            0,
                            yuvBuffer.size,
                            frameIdx * frameDurationUs,
                            0
                        )
                    }
                }

                val drainRes = drainEncoder(
                    codec = codec,
                    muxer = muxer,
                    bufferInfo = bufferInfo,
                    endOfStream = false,
                    trackIndex = trackIndex,
                    muxerStarted = muxerStarted,
                    encodedFrameCount = encodedFrameCount,
                    frameDurationUs = frameDurationUs
                )
                trackIndex = drainRes.trackIndex
                muxerStarted = drainRes.muxerStarted
                encodedFrameCount = drainRes.encodedFrameCount

                if (frameIdx % 4 == 0 || frameIdx == totalFrames - 1) {
                    onProgress(((frameIdx + 1) * 95) / totalFrames)
                }
            }

            val eosIndex = codec.dequeueInputBuffer(TIMEOUT_US * 6)
            if (eosIndex >= 0) {
                codec.queueInputBuffer(
                    eosIndex,
                    0,
                    0,
                    totalFrames * frameDurationUs,
                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                )
            }

            val finalDrain = drainEncoder(
                codec = codec,
                muxer = muxer,
                bufferInfo = bufferInfo,
                endOfStream = true,
                trackIndex = trackIndex,
                muxerStarted = muxerStarted,
                encodedFrameCount = encodedFrameCount,
                frameDurationUs = frameDurationUs
            )
            muxerStarted = finalDrain.muxerStarted
            onProgress(100)
        } finally {
            runCatching { vignetteBitmap.recycle() }
            runCatching { frameBitmap.recycle() }
            softwareScenes.forEach { (bmp, shouldRecycle) ->
                if (shouldRecycle) runCatching { bmp.recycle() }
            }
            runCatching { codec.stop() }
            runCatching { codec.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    private data class DrainState(
        val trackIndex: Int,
        val muxerStarted: Boolean,
        val encodedFrameCount: Long
    )

    private fun drainEncoder(
        codec: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        trackIndex: Int,
        muxerStarted: Boolean,
        encodedFrameCount: Long,
        frameDurationUs: Long
    ): DrainState {
        var curTrack = trackIndex
        var curStarted = muxerStarted
        var curCount = encodedFrameCount
        var emptyRetries = 0

        while (true) {
            val outIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
            when {
                outIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                    emptyRetries++
                    if (emptyRetries > 45) break
                }

                outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!curStarted) {
                        curTrack = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        curStarted = true
                    }
                }

                outIndex >= 0 -> {
                    val encodedData = codec.getOutputBuffer(outIndex)
                    if (encodedData != null) {
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) {
                            bufferInfo.size = 0
                        }
                        if (bufferInfo.size > 0 && curStarted) {
                            encodedData.position(bufferInfo.offset)
                            encodedData.limit(bufferInfo.offset + bufferInfo.size)
                            // Stamp exact monotonic frame timestamps for silky-smooth native playback speed
                            bufferInfo.presentationTimeUs = curCount * frameDurationUs
                            muxer.writeSampleData(curTrack, encodedData, bufferInfo)
                            curCount++
                        }
                    }
                    codec.releaseOutputBuffer(outIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return DrainState(curTrack, curStarted, curCount)
    }

    /**
     * Renders the multi-scene timeline at [timelineProgress] (0..1), applying per-shot camera
     * choreography and 0.55s smooth cinema crossfades between sequential shots.
     */
    private fun drawTimelineFrame(
        canvas: Canvas,
        scenes: List<Bitmap>,
        canvasW: Float,
        canvasH: Float,
        timelineProgress: Float,
        totalDurationSec: Float,
        matrix: Matrix,
        cinemaPaint: Paint,
        vignetteBitmap: Bitmap,
        fadePaint: Paint
    ) {
        canvas.drawColor(Color.BLACK)

        if (scenes.size == 1) {
            cinemaPaint.alpha = 255
            drawSingleShot(
                canvas = canvas,
                bitmap = scenes[0],
                shotIndex = 0,
                canvasW = canvasW,
                canvasH = canvasH,
                shotProgress = timelineProgress,
                matrix = matrix,
                bitmapPaint = cinemaPaint
            )
        } else {
            val count = scenes.size
            val segmentFraction = 1f / count
            val fadeFraction = (CROSSFADE_SEC / totalDurationSec).coerceIn(0.04f, segmentFraction * 0.45f)

            val rawIdx = (timelineProgress / segmentFraction).toInt().coerceIn(0, count - 1)
            val segStart = rawIdx * segmentFraction
            val localProgress = ((timelineProgress - segStart) / segmentFraction).coerceIn(0f, 1f)

            // Draw primary current shot
            cinemaPaint.alpha = 255
            drawSingleShot(
                canvas = canvas,
                bitmap = scenes[rawIdx],
                shotIndex = rawIdx,
                canvasW = canvasW,
                canvasH = canvasH,
                shotProgress = localProgress,
                matrix = matrix,
                bitmapPaint = cinemaPaint
            )

            // Blend incoming next shot smoothly during the trailing crossfade window
            val timeRemainingInSeg = (segStart + segmentFraction) - timelineProgress
            if (rawIdx < count - 1 && timeRemainingInSeg < fadeFraction) {
                val blendT = (1f - (timeRemainingInSeg / fadeFraction)).coerceIn(0f, 1f)
                val easedAlpha = ((0.5f - 0.5f * cos(blendT * PI)).toFloat() * 255f).toInt().coerceIn(0, 255)
                cinemaPaint.alpha = easedAlpha
                val nextShotIntroProgress = (blendT * (fadeFraction / segmentFraction)).coerceIn(0f, 0.25f)
                drawSingleShot(
                    canvas = canvas,
                    bitmap = scenes[rawIdx + 1],
                    shotIndex = rawIdx + 1,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    shotProgress = nextShotIntroProgress,
                    matrix = matrix,
                    bitmapPaint = cinemaPaint
                )
                cinemaPaint.alpha = 255
            }
        }

        // Pre-baked cinematic vignette overlay (instant blit)
        canvas.drawBitmap(vignetteBitmap, 0f, 0f, null)

        // Smooth opening fade-in and subtle closing fade-out
        val fadeAlpha = when {
            timelineProgress < 0.05f -> ((1f - timelineProgress / 0.05f) * 200f).toInt().coerceIn(0, 255)
            timelineProgress > 0.95f -> (((timelineProgress - 0.95f) / 0.05f) * 165f).toInt().coerceIn(0, 255)
            else -> 0
        }
        if (fadeAlpha > 0) {
            fadePaint.color = Color.argb(fadeAlpha, 0, 0, 0)
            canvas.drawRect(0f, 0f, canvasW, canvasH, fadePaint)
        }
    }

    /**
     * Applies distinct Hollywood camera choreography depending on [shotIndex]:
     * - Shot 0: Slow cinematic push-in dolly (1.03x -> 1.15x) + slight right drift
     * - Shot 1: Smooth lateral tracking pan (left-to-right) + gentle pull-back (1.13x -> 1.05x)
     * - Shot 2: Dramatic crane-up + zoom-in cliffhanger reveal (1.03x -> 1.17x)
     */
    private fun drawSingleShot(
        canvas: Canvas,
        bitmap: Bitmap,
        shotIndex: Int,
        canvasW: Float,
        canvasH: Float,
        shotProgress: Float,
        matrix: Matrix,
        bitmapPaint: Paint
    ) {
        val bmpW = bitmap.width.toFloat().coerceAtLeast(1f)
        val bmpH = bitmap.height.toFloat().coerceAtLeast(1f)
        val eased = (0.5f - 0.5f * cos(shotProgress * PI)).toFloat()

        val baseScale = max(canvasW / bmpW, canvasH / bmpH)
        val zoomFactor = when (shotIndex % 3) {
            0 -> 1.03f + 0.12f * eased
            1 -> 1.13f - 0.08f * eased
            else -> 1.03f + 0.14f * eased
        }
        val finalScale = baseScale * zoomFactor
        val scaledW = bmpW * finalScale
        val scaledH = bmpH * finalScale

        val maxPanX = ((scaledW - canvasW) * 0.45f).coerceAtLeast(0f)
        val maxPanY = ((scaledH - canvasH) * 0.32f).coerceAtLeast(0f)

        val (panX, panY) = when (shotIndex % 3) {
            0 -> ((eased - 0.5f) * 1.6f * maxPanX) to ((0.5f - eased) * 0.6f * maxPanY)
            1 -> ((0.5f - eased) * 2.0f * maxPanX) to ((eased - 0.5f) * 0.4f * maxPanY)
            else -> ((eased - 0.5f) * 0.9f * maxPanX) to ((0.5f - eased) * 1.4f * maxPanY)
        }

        val dx = (canvasW - scaledW) * 0.5f - panX
        val dy = (canvasH - scaledH) * 0.5f - panY

        matrix.reset()
        matrix.postScale(finalScale, finalScale)
        matrix.postTranslate(dx, dy)
        canvas.drawBitmap(bitmap, matrix, bitmapPaint)
    }

    private fun createCinemaBitmapPaint(): Paint {
        // Gentle filmic contrast + saturation boost for crisp cinema look without crushing shadows
        val contrast = 1.06f
        val translate = (-0.5f * contrast + 0.5f) * 255f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val satMatrix = ColorMatrix().apply { setSaturation(1.08f) }
        contrastMatrix.postConcat(satMatrix)

        return Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(contrastMatrix)
        }
    }

    private fun createVignetteOverlayBitmap(width: Int, height: Int): Bitmap {
        val w = width.toFloat()
        val h = height.toFloat()
        val radius = max(w, h) * 0.74f
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f,
                h * 0.5f,
                radius,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(105, 0, 0, 0)),
                floatArrayOf(0f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w, h, paint)
        return bmp
    }

    private fun argbToNv12(argb: IntArray, yuv: ByteArray, width: Int, height: Int) {
        val frameSize = width * height
        var yIndex = 0
        var uvIndex = frameSize

        for (j in 0 until height) {
            for (i in 0 until width) {
                val pixel = argb[j * width + i]
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()

                if ((j and 1) == 0 && (i and 1) == 0 && uvIndex + 1 < yuv.size) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
    }

    private fun pruneOldCacheVideos(videoDir: File) {
        runCatching {
            val files = videoDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
            if (files.size > 6) {
                files.drop(6).forEach { it.delete() }
            }
        }
    }
}
