package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TAG = "StudyFeedbackEngine"

enum class StudyFeedbackCue {
    POMODORO_FOCUS_COMPLETE,
    POMODORO_BREAK_COMPLETE,
    STUDY_MILESTONE,
    TOOL_STUDY_COMPLETE,
    TIMER_ACTION_TAP,
    CREDITS_EARNED,
    DAILY_STREAK_CLAIMED,
    AI_TOOL_SUCCESS,
    TOOL_OPEN,
    BUTTON_CLICK,
    TIMER_COUNTDOWN_TICK
}

data class StudyMilestone(
    val id: String,
    val title: String,
    val subtitle: String,
    val badgeLabel: String
)

data class StudyFeedbackEvent(
    val cue: StudyFeedbackCue,
    val bannerMessage: String,
    val milestone: StudyMilestone? = null
)

/**
 * Pure JVM-testable milestone evaluator for Student Zone Pomodoro sessions,
 * focused minutes, AI study sessions, and saved workspace notes.
 */
object StudyMilestoneEvaluator {

    fun evaluatePomodoroMilestones(
        completedFocusSessions: Int,
        totalFocusedMinutes: Int,
        alreadyUnlockedIds: Set<String>
    ): StudyMilestone? {
        val candidates = listOf(
            (completedFocusSessions >= 25) to StudyMilestone(
                id = "pomodoro_25_sessions",
                title = "Deep Focus Master",
                subtitle = "Completed 25 Pomodoro focus sessions!",
                badgeLabel = "25 SESSIONS"
            ),
            (completedFocusSessions >= 10) to StudyMilestone(
                id = "pomodoro_10_sessions",
                title = "Focus Champion",
                subtitle = "Completed 10 Pomodoro focus sessions!",
                badgeLabel = "10 SESSIONS"
            ),
            (completedFocusSessions >= 4) to StudyMilestone(
                id = "pomodoro_4_cycle",
                title = "Full Pomodoro Cycle",
                subtitle = "Completed 4 focus sprints — enjoy your Long Break!",
                badgeLabel = "4X CYCLE"
            ),
            (completedFocusSessions >= 1) to StudyMilestone(
                id = "pomodoro_1_first",
                title = "First Focus Sprint",
                subtitle = "Completed your first Pomodoro focus session!",
                badgeLabel = "1ST FOCUS"
            ),
            (totalFocusedMinutes >= 300) to StudyMilestone(
                id = "focus_300_min",
                title = "5-Hour Study Marathon",
                subtitle = "Logged $totalFocusedMinutes+ focused study minutes!",
                badgeLabel = "5 HOURS"
            ),
            (totalFocusedMinutes >= 60) to StudyMilestone(
                id = "focus_60_min",
                title = "1-Hour Deep Work",
                subtitle = "Logged $totalFocusedMinutes+ focused study minutes!",
                badgeLabel = "60 MIN"
            )
        )

        return candidates.firstOrNull { (reached, milestone) ->
            reached && milestone.id !in alreadyUnlockedIds
        }?.second
    }

    fun evaluateStudyHistoryMilestone(
        studyHistoryCount: Int,
        alreadyUnlockedIds: Set<String>
    ): StudyMilestone? {
        val candidates = listOf(
            50 to StudyMilestone(
                id = "study_50_runs",
                title = "Master Scholar",
                subtitle = "Completed 50 Student Zone AI study sessions!",
                badgeLabel = "50 RUNS"
            ),
            25 to StudyMilestone(
                id = "study_25_runs",
                title = "Deep Learner",
                subtitle = "Completed 25 Student Zone AI study sessions!",
                badgeLabel = "25 RUNS"
            ),
            10 to StudyMilestone(
                id = "study_10_runs",
                title = "Scholar Streak",
                subtitle = "Completed 10 Student Zone AI study sessions!",
                badgeLabel = "10 RUNS"
            ),
            5 to StudyMilestone(
                id = "study_5_runs",
                title = "Study Momentum",
                subtitle = "Completed 5 Student Zone AI study sessions!",
                badgeLabel = "5 RUNS"
            ),
            1 to StudyMilestone(
                id = "study_1_first",
                title = "First Study Spark",
                subtitle = "Completed your first Student Zone AI study session!",
                badgeLabel = "1ST RUN"
            )
        )

        return candidates.firstOrNull { (threshold, milestone) ->
            studyHistoryCount >= threshold && milestone.id !in alreadyUnlockedIds
        }?.second
    }

    fun evaluateSavedNoteMilestone(
        savedNoteCount: Int,
        alreadyUnlockedIds: Set<String>
    ): StudyMilestone? {
        val candidates = listOf(
            10 to StudyMilestone(
                id = "notes_10_saved",
                title = "Revision Library",
                subtitle = "Saved 10 study notes & flashcards to your Workspace!",
                badgeLabel = "10 NOTES"
            ),
            5 to StudyMilestone(
                id = "notes_5_saved",
                title = "Note Collector",
                subtitle = "Saved 5 study guides to your Student Workspace!",
                badgeLabel = "5 NOTES"
            ),
            1 to StudyMilestone(
                id = "notes_1_first",
                title = "Knowledge Vault",
                subtitle = "Saved your first study note for offline review & export!",
                badgeLabel = "1ST NOTE"
            )
        )

        return candidates.firstOrNull { (threshold, milestone) ->
            savedNoteCount >= threshold && milestone.id !in alreadyUnlockedIds
        }?.second
    }
}

/**
 * Synthesizes gentle, warm harmonic PCM chimes (16-bit mono @ 24kHz) without external asset dependencies.
 */
object ChimeSynthesizer {
    const val SAMPLE_RATE = 24_000
    private val sampleCache = ConcurrentHashMap<StudyFeedbackCue, ShortArray>()

    private data class ChimeNote(
        val freqHz: Double,
        val startMs: Int,
        val durationMs: Int,
        val gain: Double,
        val attackSec: Double = 0.015,
        val decayRate: Double = 6.2
    )

    fun synthesizeCueSamples(cue: StudyFeedbackCue): ShortArray {
        sampleCache[cue]?.let { return it }

        val notes = when (cue) {
            StudyFeedbackCue.POMODORO_FOCUS_COMPLETE -> listOf(
                ChimeNote(523.25, startMs = 0, durationMs = 240, gain = 0.22),    // C5
                ChimeNote(659.25, startMs = 110, durationMs = 260, gain = 0.22),  // E5
                ChimeNote(783.99, startMs = 220, durationMs = 420, gain = 0.24)   // G5
            )
            StudyFeedbackCue.POMODORO_BREAK_COMPLETE -> listOf(
                ChimeNote(392.00, startMs = 0, durationMs = 220, gain = 0.20),    // G4
                ChimeNote(523.25, startMs = 130, durationMs = 360, gain = 0.22)   // C5
            )
            StudyFeedbackCue.STUDY_MILESTONE -> listOf(
                ChimeNote(523.25, startMs = 0, durationMs = 180, gain = 0.20),    // C5
                ChimeNote(659.25, startMs = 95, durationMs = 200, gain = 0.21),   // E5
                ChimeNote(783.99, startMs = 190, durationMs = 240, gain = 0.22),  // G5
                ChimeNote(1046.50, startMs = 290, durationMs = 460, gain = 0.24)  // C6
            )
            StudyFeedbackCue.TOOL_STUDY_COMPLETE -> listOf(
                ChimeNote(880.00, startMs = 0, durationMs = 200, gain = 0.16)     // Soft A5 ping
            )
            StudyFeedbackCue.CREDITS_EARNED -> listOf(
                ChimeNote(783.99, startMs = 0, durationMs = 140, gain = 0.16),    // G5 soft coin sparkle
                ChimeNote(987.77, startMs = 65, durationMs = 165, gain = 0.17),   // B5
                ChimeNote(1174.66, startMs = 135, durationMs = 245, gain = 0.18)  // D6
            )
            StudyFeedbackCue.DAILY_STREAK_CLAIMED -> listOf(
                ChimeNote(698.46, startMs = 0, durationMs = 150, gain = 0.17),    // F5 celebratory rise
                ChimeNote(880.00, startMs = 75, durationMs = 170, gain = 0.18),   // A5
                ChimeNote(1046.50, startMs = 150, durationMs = 210, gain = 0.19), // C6
                ChimeNote(1396.91, startMs = 230, durationMs = 300, gain = 0.19)  // F6
            )
            StudyFeedbackCue.AI_TOOL_SUCCESS -> listOf(
                ChimeNote(659.25, startMs = 0, durationMs = 130, gain = 0.15),    // E5 delicate AI confirm
                ChimeNote(987.77, startMs = 65, durationMs = 215, gain = 0.17)    // B5
            )
            StudyFeedbackCue.TOOL_OPEN -> listOf(
                ChimeNote(523.25, startMs = 0, durationMs = 75, gain = 0.085, attackSec = 0.008, decayRate = 7.0),   // C5 soft launch shimmer
                ChimeNote(783.99, startMs = 34, durationMs = 95, gain = 0.095, attackSec = 0.008, decayRate = 6.5),  // G5
                ChimeNote(1046.50, startMs = 70, durationMs = 125, gain = 0.105, attackSec = 0.010, decayRate = 6.0) // C6 airy lift
            )
            StudyFeedbackCue.BUTTON_CLICK -> listOf(
                ChimeNote(720.00, startMs = 0, durationMs = 30, gain = 0.08, attackSec = 0.002, decayRate = 9.5)     // Crisp whisper-soft UI glass click
            )
            StudyFeedbackCue.TIMER_COUNTDOWN_TICK -> listOf(
                ChimeNote(660.00, startMs = 0, durationMs = 65, gain = 0.115, attackSec = 0.004, decayRate = 8.0)    // Warm final 3-2-1 countdown tick
            )
            StudyFeedbackCue.TIMER_ACTION_TAP -> return ShortArray(0)
        }

        val totalMs = notes.maxOf { it.startMs + it.durationMs }
        val totalSamples = (totalMs * SAMPLE_RATE) / 1000
        if (totalSamples <= 0) return ShortArray(0)

        val mix = DoubleArray(totalSamples)
        for (note in notes) {
            val startSample = (note.startMs * SAMPLE_RATE) / 1000
            val lengthSamples = (note.durationMs * SAMPLE_RATE) / 1000
            val attackSamples = (note.attackSec * SAMPLE_RATE).roundToInt().coerceAtLeast(1)
            val endSample = (startSample + lengthSamples).coerceAtMost(totalSamples)

            for (i in startSample until endSample) {
                val localIdx = i - startSample
                val tSec = localIdx.toDouble() / SAMPLE_RATE.toDouble()
                val attack = if (localIdx < attackSamples) {
                    localIdx.toDouble() / attackSamples.toDouble()
                } else {
                    1.0
                }
                val decay = exp(-note.decayRate * (localIdx.toDouble() / lengthSamples.toDouble()))
                val tailFadeSamples = ((0.008).coerceAtMost(note.durationMs / 4000.0) * SAMPLE_RATE)
                    .roundToInt()
                    .coerceAtLeast(1)
                val remaining = endSample - i
                val tail = if (remaining < tailFadeSamples) {
                    remaining.toDouble() / tailFadeSamples.toDouble()
                } else {
                    1.0
                }

                // Warm fundamental + subtle octave shimmer
                val tone = sin(2.0 * PI * note.freqHz * tSec) * 0.85 +
                    sin(2.0 * PI * (note.freqHz * 2.0) * tSec) * 0.15

                mix[i] += tone * note.gain * attack * decay * tail
            }
        }

        val rendered = ShortArray(totalSamples) { idx ->
            val clamped = mix[idx].coerceIn(-0.92, 0.92)
            (clamped * Short.MAX_VALUE).roundToInt().toShort()
        }
        sampleCache[cue] = rendered
        return rendered
    }
}

/**
 * Pure Kotlin haptic waveform definitions so subtle tactile timing & amplitude curves
 * can be validated in JVM unit tests alongside synthesized chimes.
 */
data class HapticPatternSpec(
    val timingsMs: LongArray,
    val amplitudes: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HapticPatternSpec) return false
        return timingsMs.contentEquals(other.timingsMs) && amplitudes.contentEquals(other.amplitudes)
    }

    override fun hashCode(): Int {
        return 31 * timingsMs.contentHashCode() + amplitudes.contentHashCode()
    }
}

object HapticPatternCatalog {
    fun patternFor(cue: StudyFeedbackCue): HapticPatternSpec = when (cue) {
        StudyFeedbackCue.POMODORO_FOCUS_COMPLETE -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 40L, 80L, 65L),
            amplitudes = intArrayOf(0, 150, 0, 220)
        )
        StudyFeedbackCue.POMODORO_BREAK_COMPLETE -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 30L, 70L, 35L),
            amplitudes = intArrayOf(0, 110, 0, 140)
        )
        StudyFeedbackCue.STUDY_MILESTONE -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 32L, 60L, 42L, 60L, 75L),
            amplitudes = intArrayOf(0, 125, 0, 175, 0, 240)
        )
        StudyFeedbackCue.TOOL_STUDY_COMPLETE -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 22L),
            amplitudes = intArrayOf(0, 95)
        )
        StudyFeedbackCue.TIMER_ACTION_TAP -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 14L),
            amplitudes = intArrayOf(0, 75)
        )
        StudyFeedbackCue.CREDITS_EARNED -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 18L, 45L, 28L),
            amplitudes = intArrayOf(0, 95, 0, 145)
        )
        StudyFeedbackCue.DAILY_STREAK_CLAIMED -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 20L, 50L, 26L, 50L, 38L),
            amplitudes = intArrayOf(0, 90, 0, 130, 0, 175)
        )
        StudyFeedbackCue.AI_TOOL_SUCCESS -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 16L, 42L, 24L),
            amplitudes = intArrayOf(0, 80, 0, 115)
        )
        StudyFeedbackCue.TOOL_OPEN -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 10L, 26L, 14L),
            amplitudes = intArrayOf(0, 62, 0, 92)
        )
        StudyFeedbackCue.BUTTON_CLICK -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 8L),
            amplitudes = intArrayOf(0, 42)
        )
        StudyFeedbackCue.TIMER_COUNTDOWN_TICK -> HapticPatternSpec(
            timingsMs = longArrayOf(0L, 12L),
            amplitudes = intArrayOf(0, 58)
        )
    }
}

/**
 * Plays subtle audio chimes and nuanced haptic vibration patterns for tool launches,
 * UI button clicks, Pomodoro countdowns & completions, credit rewards, and AI outputs.
 * Respects device ringer mode and user preferences.
 */
class StudyFeedbackPlayer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lastClickAudioMs = AtomicLong(0L)

    fun play(
        cue: StudyFeedbackCue,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean
    ) {
        if (cue == StudyFeedbackCue.BUTTON_CLICK) {
            val now = System.currentTimeMillis()
            val prev = lastClickAudioMs.get()
            if (now - prev < 45L || !lastClickAudioMs.compareAndSet(prev, now)) {
                return
            }
        }
        if (hapticsEnabled) {
            triggerHapticPattern(cue)
        }
        if (soundEnabled && cue != StudyFeedbackCue.TIMER_ACTION_TAP && canPlaySubtleChime()) {
            val samples = ChimeSynthesizer.synthesizeCueSamples(cue)
            if (samples.isNotEmpty()) {
                scope.launch {
                    playPcmSamples(samples)
                }
            }
        }
    }

    private fun canPlaySubtleChime(): Boolean {
        return try {
            val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            audioManager == null || audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
        } catch (_: Throwable) {
            true
        }
    }

    private fun triggerHapticPattern(cue: StudyFeedbackCue) {
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator == null || !vibrator.hasVibrator()) return

            val pattern = HapticPatternCatalog.patternFor(cue)
            val timings = pattern.timingsMs
            val amplitudes = pattern.amplitudes

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(timings, amplitudes, -1)
                } else {
                    VibrationEffect.createWaveform(timings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(timings, -1)
            }
        } catch (t: Throwable) {
            Log.d(TAG, "Haptic trigger skipped: ${t.message}")
        }
    }

    private suspend fun playPcmSamples(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val byteSize = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                ChimeSynthesizer.SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(byteSize)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(ChimeSynthesizer.SAMPLE_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }

            track.play()
            track.write(samples, 0, samples.size)
            val durationMs = ((samples.size.toLong() * 1000L) / ChimeSynthesizer.SAMPLE_RATE.toLong()) + 90L
            delay(durationMs)
        } catch (t: Throwable) {
            Log.d(TAG, "Audio chime playback skipped: ${t.message}")
        } finally {
            try {
                track?.stop()
            } catch (_: Throwable) {
            }
            try {
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }
}
