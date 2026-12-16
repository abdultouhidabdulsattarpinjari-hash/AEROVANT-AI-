package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.util.StudyFeedbackCue

/**
 * CompositionLocal providing a centralized subtle audio & haptic sound-effect trigger
 * across Compose screens for button clicks, tool launches, and timer feedback.
 * Always respects the user's Subtle Sound Effects & Haptics preferences in Settings.
 */
val LocalStudioSoundEffects = compositionLocalOf<(StudyFeedbackCue) -> Unit> { {} }

@Composable
fun rememberButtonClickTrigger(): () -> Unit {
    val trigger = LocalStudioSoundEffects.current
    return { trigger(StudyFeedbackCue.BUTTON_CLICK) }
}
