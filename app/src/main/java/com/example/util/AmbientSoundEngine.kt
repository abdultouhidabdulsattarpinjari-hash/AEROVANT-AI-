package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val TAG = "AmbientSoundEngine"

enum class AmbientTrack(
    val id: String,
    val title: String,
    val subtitle: String
) {
    RAIN(
        id = "rain",
        title = "Gentle Rain",
        subtitle = "Soft rainfall & distant droplets"
    ),
    WHITE_NOISE(
        id = "white_noise",
        title = "Warm White Noise",
        subtitle = "Filtered pink-balanced focus hush"
    ),
    LOFI_BEATS(
        id = "lofi_beats",
        title = "Lo-Fi Beats",
        subtitle = "72 BPM chill Rhodes chords & brushed drums"
    ),
    DEEP_BROWN(
        id = "deep_brown",
        title = "Brown Focus Noise",
        subtitle = "Deep low-rumble concentration blanket"
    );

    companion object {
        fun fromId(id: String?): AmbientTrack =
            entries.firstOrNull { it.id == id } ?: RAIN
    }
}

/**
 * Stateful, pure-Kotlin procedural audio synthesizer generating seamless, zero-click
 * 16-bit PCM chunks (22,050 Hz mono) for relaxing Pomodoro background study audio.
 */
class AmbientAudioSynthesizer(seed: Int = 2026) {

    private val rng = Random(seed)
    private var sampleIndex: Long = 0L

    // Pink / filtered white noise state (Voss-style 5-band running filter)
    private var b0 = 0.0
    private var b1 = 0.0
    private var b2 = 0.0
    private var lpState = 0.0
    private var brownState = 0.0

    // Raindrop transient state
    private var dropAmp = 0.0
    private var dropFreq = 900.0
    private var dropPhase = 0.0

    // Lo-Fi percussion & vinyl state
    private var kickEnv = 0.0
    private var kickPhase = 0.0
    private var snareEnv = 0.0
    private var hatEnv = 0.0
    private var lastBeatIndex = -1L

    fun reset() {
        sampleIndex = 0L
        b0 = 0.0
        b1 = 0.0
        b2 = 0.0
        lpState = 0.0
        brownState = 0.0
        dropAmp = 0.0
        dropPhase = 0.0
        kickEnv = 0.0
        kickPhase = 0.0
        snareEnv = 0.0
        hatEnv = 0.0
        lastBeatIndex = -1L
    }

    fun nextChunk(
        track: AmbientTrack,
        sampleCount: Int = CHUNK_SAMPLES,
        volume: Float = 0.5f,
        fadeInSamples: Int = 0
    ): ShortArray {
        if (sampleCount <= 0) return ShortArray(0)
        val clampedVol = volume.coerceIn(0f, 1f).toDouble()
        val out = ShortArray(sampleCount)

        for (i in 0 until sampleCount) {
            val raw = when (track) {
                AmbientTrack.RAIN -> nextRainSample()
                AmbientTrack.WHITE_NOISE -> nextWarmWhiteNoiseSample()
                AmbientTrack.LOFI_BEATS -> nextLofiBeatSample()
                AmbientTrack.DEEP_BROWN -> nextBrownNoiseSample()
            }

            val fadeGain = if (fadeInSamples > 0 && sampleIndex < fadeInSamples) {
                sampleIndex.toDouble() / fadeInSamples.toDouble()
            } else {
                1.0
            }

            val scaled = (raw * clampedVol * fadeGain).coerceIn(-0.92, 0.92)
            out[i] = (scaled * Short.MAX_VALUE).roundToInt().toShort()
            sampleIndex++
        }
        return out
    }

    private fun nextWhiteDouble(): Double = rng.nextDouble(-1.0, 1.0)

    private fun nextPinkDouble(): Double {
        val white = nextWhiteDouble()
        b0 = 0.99765 * b0 + white * 0.0990460
        b1 = 0.96300 * b1 + white * 0.2965164
        b2 = 0.57000 * b2 + white * 1.0526913
        return (b0 + b1 + b2 + white * 0.1848) * 0.11
    }

    private fun nextRainSample(): Double {
        val pink = nextPinkDouble()
        // Gentle low-pass smoothing for realistic window-pane rainfall
        lpState = lpState * 0.72 + pink * 0.28

        // Slow organic wind/rain swell (~0.11 Hz)
        val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
        val swell = 0.78 + 0.22 * sin(2.0 * PI * 0.11 * t)

        // Occasional delicate raindrop splash resonance
        if (dropAmp < 0.002 && rng.nextDouble() < 0.00055) {
            dropAmp = rng.nextDouble(0.05, 0.13)
            dropFreq = rng.nextDouble(520.0, 1180.0)
            dropPhase = 0.0
        }
        val dropSample = if (dropAmp > 0.001) {
            dropPhase += 2.0 * PI * dropFreq / SAMPLE_RATE.toDouble()
            val s = sin(dropPhase) * dropAmp
            dropAmp *= 0.9965
            s
        } else {
            0.0
        }

        return (lpState * swell * 0.85) + dropSample
    }

    private fun nextWarmWhiteNoiseSample(): Double {
        // Blend soft pink spectrum with white noise and smooth harsh >5kHz highs
        val white = nextWhiteDouble() * 0.20
        val pink = nextPinkDouble() * 0.75
        val mixed = white + pink
        lpState = lpState * 0.52 + mixed * 0.48
        return lpState * 0.75
    }

    private fun nextBrownNoiseSample(): Double {
        val white = nextWhiteDouble()
        brownState = (brownState + white * 0.032).coerceIn(-1.0, 1.0)
        brownState *= 0.997
        val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
        val calmBreathing = 0.88 + 0.12 * sin(2.0 * PI * 0.07 * t)
        return brownState * 1.55 * calmBreathing
    }

    private fun nextLofiBeatSample(): Double {
        val t = sampleIndex.toDouble() / SAMPLE_RATE.toDouble()
        // 72 BPM -> 0.8333s per beat, eighth-note grid = 2.4 notes/sec
        val beatRate = 72.0 / 60.0 // 1.2 beats/sec
        val beatPos = t * beatRate
        val eighthIndex = (beatPos * 2.0).toLong()

        if (eighthIndex != lastBeatIndex) {
            lastBeatIndex = eighthIndex
            val stepInBar = (eighthIndex % 8L).toInt()
            // Relaxed lo-fi drum groove (Kick on 0, 3; Snare/rim on 2, 6; soft brushed hat on every eighth)
            if (stepInBar == 0 || stepInBar == 3) {
                kickEnv = 1.0
                kickPhase = 0.0
            }
            if (stepInBar == 2 || stepInBar == 6) {
                snareEnv = 1.0
            }
            hatEnv = if (stepInBar % 2 == 0) 0.55 else 0.35
        }

        // 4-bar jazz progression: Fmaj7 -> Em7 -> Dm7 -> Cmaj7 (1 bar = 4 beats)
        val barIndex = ((beatPos / 4.0).toLong() % 4L).toInt()
        val barProgress = (beatPos / 4.0) % 1.0
        val chordFreqs = LOFI_CHORDS[barIndex]

        // Soft Rhodes chord envelope (warm attack, gentle sustain across bar)
        val barAttack = (barProgress / 0.04).coerceIn(0.0, 1.0)
        val barDecay = exp(-1.15 * barProgress)
        var chordSample = 0.0
        for (freq in chordFreqs) {
            val fund = sin(2.0 * PI * freq * t)
            val overtone = sin(2.0 * PI * (freq * 2.0) * t) * 0.16
            chordSample += (fund + overtone)
        }
        chordSample = (chordSample / chordFreqs.size.toDouble()) * 0.28 * barAttack * barDecay

        // Warm pitch-swept soft lo-fi kick
        val kickSample = if (kickEnv > 0.002) {
            val instantaneousFreq = 46.0 + 78.0 * kickEnv
            kickPhase += 2.0 * PI * instantaneousFreq / SAMPLE_RATE.toDouble()
            val s = sin(kickPhase) * kickEnv * 0.34
            kickEnv *= 0.9986
            s
        } else {
            0.0
        }

        // Soft brushed snare + closed lo-fi hat
        val noise = nextWhiteDouble()
        val snareSample = if (snareEnv > 0.002) {
            lpState = lpState * 0.65 + noise * 0.35
            val s = lpState * snareEnv * 0.16
            snareEnv *= 0.9972
            s
        } else {
            0.0
        }

        val hatSample = if (hatEnv > 0.002) {
            val s = (noise - lpState) * hatEnv * 0.045
            hatEnv *= 0.9935
            s
        } else {
            0.0
        }

        // Subtle warm vinyl floor
        val vinylNoise = nextPinkDouble() * 0.045
        val crackle = if (rng.nextDouble() < 0.00025) rng.nextDouble(-0.04, 0.04) else 0.0

        return (chordSample + kickSample + snareSample + hatSample + vinylNoise + crackle) * 0.95
    }

    companion object {
        const val SAMPLE_RATE = 22_050
        const val CHUNK_SAMPLES = 4_410 // 200ms streaming frames

        private val LOFI_CHORDS = listOf(
            // Fmaj7: F3, A3, C4, E4
            doubleArrayOf(174.61, 220.00, 261.63, 329.63),
            // Em7: E3, G3, B3, D4
            doubleArrayOf(164.81, 196.00, 246.94, 293.66),
            // Dm7: D3, F3, A3, C4
            doubleArrayOf(146.83, 174.61, 220.00, 261.63),
            // Cmaj7: C3, E3, G3, B3
            doubleArrayOf(130.81, 164.81, 196.00, 246.94)
        )
    }
}

/**
 * Streams real-time synthesized ambient tracks smoothly on Android AudioTrack
 * for distraction-free Pomodoro study sessions.
 */
class AmbientSoundPlayer {

    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "AerovantAmbientAudio").apply { isDaemon = true }
    }
    private val scope = CoroutineScope(SupervisorJob() + audioExecutor.asCoroutineDispatcher())
    private val synthesizer = AmbientAudioSynthesizer()
    private var playbackJob: Job? = null

    @Volatile
    private var currentTrack: AmbientTrack = AmbientTrack.RAIN

    @Volatile
    private var currentVolume: Float = 0.45f

    @Volatile
    private var isPlaying: Boolean = false

    fun updateState(
        playing: Boolean,
        track: AmbientTrack,
        volume: Float
    ) {
        val clampedVol = volume.coerceIn(0f, 1f)
        val trackChanged = track != currentTrack
        currentVolume = clampedVol
        currentTrack = track

        if (!playing) {
            if (isPlaying) {
                stop()
            }
            return
        }

        if (!isPlaying || trackChanged) {
            startOrSwitch(track)
        }
    }

    private fun startOrSwitch(track: AmbientTrack) {
        playbackJob?.cancel()
        isPlaying = true
        synthesizer.reset()

        playbackJob = scope.launch {
            var audioTrack: AudioTrack? = null
            try {
                val minBufBytes = AudioTrack.getMinBufferSize(
                    AmbientAudioSynthesizer.SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(AmbientAudioSynthesizer.CHUNK_SAMPLES * 4)

                audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(AmbientAudioSynthesizer.SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (audioTrack.state != AudioTrack.STATE_INITIALIZED) {
                    audioTrack.release()
                    return@launch
                }

                audioTrack.play()
                val fadeInSamples = AmbientAudioSynthesizer.SAMPLE_RATE / 3 // ~330ms smooth fade-in

                while (isActive && isPlaying) {
                    val activeTrack = currentTrack
                    val samples = synthesizer.nextChunk(
                        track = activeTrack,
                        sampleCount = AmbientAudioSynthesizer.CHUNK_SAMPLES,
                        volume = currentVolume,
                        fadeInSamples = fadeInSamples
                    )
                    val written = audioTrack.write(samples, 0, samples.size)
                    if (written < 0) break
                }
            } catch (t: Throwable) {
                Log.d(TAG, "Ambient audio stream stopped: ${t.message}")
            } finally {
                try {
                    audioTrack?.pause()
                    audioTrack?.flush()
                    audioTrack?.stop()
                } catch (_: Throwable) {
                }
                try {
                    audioTrack?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun stop() {
        isPlaying = false
        playbackJob?.cancel()
        playbackJob = null
    }

    fun release() {
        stop()
        try {
            audioExecutor.shutdownNow()
        } catch (_: Throwable) {
        }
    }
}
