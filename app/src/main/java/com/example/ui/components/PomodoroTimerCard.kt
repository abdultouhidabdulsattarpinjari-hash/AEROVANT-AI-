package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AerovantAmber
import com.example.ui.theme.AerovantCyan
import com.example.ui.theme.AerovantElectricBlue
import com.example.ui.theme.AerovantEmerald
import com.example.ui.theme.AerovantViolet
import com.example.ui.viewmodel.PomodoroPhase
import com.example.ui.viewmodel.PomodoroPreset
import com.example.ui.viewmodel.PomodoroUiState
import com.example.ui.viewmodel.StudentZoneViewModel
import com.example.util.AmbientTrack
import com.example.util.StudyMilestone
import kotlin.math.roundToInt

@Composable
fun PomodoroTimerCard(
    state: PomodoroUiState,
    onToggleStartPause: () -> Unit,
    onReset: () -> Unit,
    onSkipPhase: () -> Unit,
    onSelectPhase: (PomodoroPhase) -> Unit,
    onUpdateIntervals: (focusMin: Int, shortBreakMin: Int, longBreakMin: Int) -> Unit,
    onApplyPreset: (PomodoroPreset) -> Unit,
    onUpdateTaskLabel: (String) -> Unit,
    latestMilestone: StudyMilestone? = null,
    onDismissMilestone: () -> Unit = {},
    onToggleSound: () -> Unit = {},
    onToggleHaptics: () -> Unit = {},
    onPreviewFeedback: () -> Unit = {},
    onSelectAmbientTrack: (AmbientTrack) -> Unit = {},
    onToggleAmbientPlayback: () -> Unit = {},
    onAmbientVolumeChange: (Float) -> Unit = {},
    onToggleAutoPlayAmbientOnFocus: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val colorScheme = MaterialTheme.colorScheme
    var showCustomizePanel by remember { mutableStateOf(false) }

    val phaseAccent = when (state.phase) {
        PomodoroPhase.FOCUS -> AerovantCyan
        PomodoroPhase.SHORT_BREAK -> AerovantEmerald
        PomodoroPhase.LONG_BREAK -> AerovantViolet
    }
    val secondaryAccent = when (state.phase) {
        PomodoroPhase.FOCUS -> AerovantElectricBlue
        PomodoroPhase.SHORT_BREAK -> AerovantCyan
        PomodoroPhase.LONG_BREAK -> Color(0xFFEC4899)
    }

    val animatedProgress by animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "pomodoro_ring_progress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pomodoro_timer_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(
                listOf(phaseAccent.copy(alpha = 0.65f), secondaryAccent.copy(alpha = 0.45f))
            )
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row: Title, session streak badge, Customize toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(phaseAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Pomodoro Timer",
                            tint = phaseAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "POMODORO STUDY TIMER",
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseAccent,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = AerovantAmber,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "${state.completedFocusSessions} sessions • ${state.totalFocusedMinutes}m focused",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (state.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onToggleSound()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pomodoro_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (state.soundEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = if (state.soundEnabled) "Mute study chimes" else "Enable study chimes",
                            tint = if (state.soundEnabled) phaseAccent else colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            onToggleHaptics()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pomodoro_haptics_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Vibration,
                            contentDescription = if (state.hapticsEnabled) "Disable haptic feedback" else "Enable haptic feedback",
                            tint = if (state.hapticsEnabled) AerovantEmerald else colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }

                    IconButton(
                        onClick = { showCustomizePanel = !showCustomizePanel },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pomodoro_customize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = if (showCustomizePanel) "Hide interval settings" else "Customize focus intervals",
                            tint = if (showCustomizePanel) phaseAccent else colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Celebratory Milestone Banner when unlocked
            AnimatedVisibility(
                visible = latestMilestone != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                latestMilestone?.let { milestone ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("pomodoro_milestone_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = AerovantAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, AerovantAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Milestone unlocked",
                                tint = AerovantAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${milestone.badgeLabel} • ${milestone.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = milestone.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            IconButton(
                                onClick = onDismissMilestone,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss milestone banner",
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Phase selector chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PomodoroPhase.entries.forEach { phase ->
                    val mins = when (phase) {
                        PomodoroPhase.FOCUS -> state.focusMinutes
                        PomodoroPhase.SHORT_BREAK -> state.shortBreakMinutes
                        PomodoroPhase.LONG_BREAK -> state.longBreakMinutes
                    }
                    val selected = state.phase == phase
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (state.hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelectPhase(phase)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pomodoro_phase_${phase.name.lowercase()}"),
                        label = {
                            Text(
                                text = "${phase.shortLabel} (${mins}m)",
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = phaseAccent,
                            selectedLabelColor = Color.White,
                            containerColor = colorScheme.surfaceVariant,
                            labelColor = colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Central Timer Ring + Digital Readout
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                val trackColor = colorScheme.surfaceVariant
                Box(
                    modifier = Modifier.size(164.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(164.dp)) {
                        val strokePx = 11.dp.toPx()
                        val arcDiameter = size.minDimension - strokePx
                        val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                        val arcSize = Size(arcDiameter, arcDiameter)

                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        val sweep = (360f * animatedProgress).coerceIn(0f, 360f)
                        if (sweep > 0.5f) {
                            drawArc(
                                brush = Brush.linearGradient(listOf(phaseAccent, secondaryAccent)),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.phase.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = state.formattedTime,
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFeatureSettings = "tnum",
                                fontSize = 34.sp
                            ),
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("pomodoro_time_text")
                        )
                        if (state.focusTaskLabel.isNotBlank()) {
                            Text(
                                text = state.focusTaskLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        } else {
                            Text(
                                text = if (state.isRunning) "In progress" else "Ready",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Controls Row (48dp+ touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (state.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onReset()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pomodoro_reset_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reset timer",
                        modifier = Modifier.size(18.dp)
                    )
                }

                Button(
                    onClick = {
                        if (state.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onToggleStartPause()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pomodoro_play_pause_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isRunning) AerovantAmber else phaseAccent,
                        contentColor = if (state.isRunning) Color(0xFF0F172A) else Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (state.isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.isRunning) "Pause" else "Start ${state.phase.shortLabel}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (state.hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onSkipPhase()
                    },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pomodoro_skip_button"),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Skip to next phase",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Ambient Focus Sound Generator Strip
            AmbientFocusMixerPanel(
                selectedTrack = state.selectedAmbientTrack,
                isPlaying = state.isAmbientPlaying,
                volume = state.ambientVolume,
                autoPlayOnFocus = state.autoPlayAmbientOnFocus,
                hapticsEnabled = state.hapticsEnabled,
                onSelectTrack = onSelectAmbientTrack,
                onTogglePlayback = onToggleAmbientPlayback,
                onVolumeChange = onAmbientVolumeChange,
                onToggleAutoPlayOnFocus = onToggleAutoPlayAmbientOnFocus
            )

            // Expandable Customizable Focus & Break Intervals Panel
            AnimatedVisibility(
                visible = showCustomizePanel,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .testTag("pomodoro_customize_panel"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = colorScheme.outline.copy(alpha = 0.5f))

                    Text(
                        text = "CUSTOMIZE FOCUS & BREAK INTERVALS",
                        style = MaterialTheme.typography.labelSmall,
                        color = phaseAccent,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )

                    // 1-tap Presets
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(StudentZoneViewModel.DEFAULT_POMODORO_PRESETS) { preset ->
                            val isSelected = state.focusMinutes == preset.focusMinutes &&
                                state.shortBreakMinutes == preset.shortBreakMinutes
                            FilterChip(
                                selected = isSelected,
                                onClick = { onApplyPreset(preset) },
                                modifier = Modifier.testTag("pomodoro_preset_${preset.focusMinutes}"),
                                label = { Text(preset.title, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AerovantElectricBlue,
                                    selectedLabelColor = Color.White,
                                    containerColor = colorScheme.surfaceVariant,
                                    labelColor = colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }

                    // Focus Interval Slider + Steppers
                    IntervalSliderRow(
                        label = "Focus Interval",
                        minutes = state.focusMinutes,
                        minMinutes = StudentZoneViewModel.MIN_FOCUS_MIN,
                        maxMinutes = StudentZoneViewModel.MAX_FOCUS_MIN,
                        accent = AerovantCyan,
                        minusTestTag = "pomodoro_focus_minus",
                        plusTestTag = "pomodoro_focus_plus",
                        onChangeMinutes = { newFocus ->
                            onUpdateIntervals(newFocus, state.shortBreakMinutes, state.longBreakMinutes)
                        }
                    )

                    // Short Break Slider + Steppers
                    IntervalSliderRow(
                        label = "Short Break",
                        minutes = state.shortBreakMinutes,
                        minMinutes = StudentZoneViewModel.MIN_SHORT_BREAK_MIN,
                        maxMinutes = StudentZoneViewModel.MAX_SHORT_BREAK_MIN,
                        accent = AerovantEmerald,
                        minusTestTag = "pomodoro_short_minus",
                        plusTestTag = "pomodoro_short_plus",
                        onChangeMinutes = { newShort ->
                            onUpdateIntervals(state.focusMinutes, newShort, state.longBreakMinutes)
                        }
                    )

                    // Long Break Slider + Steppers
                    IntervalSliderRow(
                        label = "Long Break (every 4 sessions)",
                        minutes = state.longBreakMinutes,
                        minMinutes = StudentZoneViewModel.MIN_LONG_BREAK_MIN,
                        maxMinutes = StudentZoneViewModel.MAX_LONG_BREAK_MIN,
                        accent = AerovantViolet,
                        minusTestTag = "pomodoro_long_minus",
                        plusTestTag = "pomodoro_long_plus",
                        onChangeMinutes = { newLong ->
                            onUpdateIntervals(state.focusMinutes, state.shortBreakMinutes, newLong)
                        }
                    )

                    // Study Goal Tag
                    OutlinedTextField(
                        value = state.focusTaskLabel,
                        onValueChange = onUpdateTaskLabel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pomodoro_task_input"),
                        singleLine = true,
                        label = { Text("Study Goal (optional)", fontSize = 12.sp) },
                        placeholder = {
                            Text(
                                "e.g., Biology Flashcards or Calculus Practice",
                                color = colorScheme.onSurfaceVariant,
                                fontSize = 12.sp
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colorScheme.surfaceVariant,
                            unfocusedContainerColor = colorScheme.surfaceVariant,
                            focusedBorderColor = phaseAccent,
                            unfocusedBorderColor = colorScheme.outline,
                            focusedTextColor = colorScheme.onSurface,
                            unfocusedTextColor = colorScheme.onSurface
                        )
                    )

                    // Sound Chimes & Haptic Feedback Preview Row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Completion Chimes & Haptics",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Audio: ${if (state.soundEnabled) "On" else "Muted"} • Haptics: ${if (state.hapticsEnabled) "On" else "Off"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            OutlinedButton(
                                onClick = onPreviewFeedback,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pomodoro_preview_feedback_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = phaseAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Preview", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IntervalSliderRow(
    label: String,
    minutes: Int,
    minMinutes: Int,
    maxMinutes: Int,
    accent: Color,
    minusTestTag: String,
    plusTestTag: String,
    onChangeMinutes: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = colorScheme.surfaceVariant
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onChangeMinutes((minutes - 1).coerceAtLeast(minMinutes)) },
                        enabled = minutes > minMinutes,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(minusTestTag)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease $label",
                            tint = if (minutes > minMinutes) accent else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colorScheme.surface
                    ) {
                        Text(
                            text = "${minutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = { onChangeMinutes((minutes + 1).coerceAtMost(maxMinutes)) },
                        enabled = minutes < maxMinutes,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag(plusTestTag)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase $label",
                            tint = if (minutes < maxMinutes) accent else colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Slider(
                value = minutes.toFloat(),
                onValueChange = { onChangeMinutes(it.roundToInt().coerceIn(minMinutes, maxMinutes)) },
                valueRange = minMinutes.toFloat()..maxMinutes.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = colorScheme.outline.copy(alpha = 0.4f)
                )
            )
        }
    }
}

@Composable
private fun AmbientFocusMixerPanel(
    selectedTrack: AmbientTrack,
    isPlaying: Boolean,
    volume: Float,
    autoPlayOnFocus: Boolean,
    hapticsEnabled: Boolean,
    onSelectTrack: (AmbientTrack) -> Unit,
    onTogglePlayback: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleAutoPlayOnFocus: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val trackAccent = when (selectedTrack) {
        AmbientTrack.RAIN -> AerovantCyan
        AmbientTrack.WHITE_NOISE -> AerovantElectricBlue
        AmbientTrack.LOFI_BEATS -> AerovantViolet
        AmbientTrack.DEEP_BROWN -> AerovantEmerald
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ambient_focus_mixer_panel"),
        shape = RoundedCornerShape(16.dp),
        color = colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (isPlaying) trackAccent.copy(alpha = 0.65f) else colorScheme.outline.copy(alpha = 0.55f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(trackAccent.copy(alpha = if (isPlaying) 0.24f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.GraphicEq else Icons.Default.Headphones,
                            contentDescription = "Ambient focus audio",
                            tint = trackAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "AMBIENT FOCUS AUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = trackAccent,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = if (isPlaying) {
                                "Playing • ${selectedTrack.title}"
                            } else {
                                "${selectedTrack.title} • ${selectedTrack.subtitle}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = CircleShape,
                    color = if (isPlaying) trackAccent else colorScheme.surface,
                    border = BorderStroke(1.dp, trackAccent.copy(alpha = 0.6f))
                ) {
                    IconButton(
                        onClick = {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onTogglePlayback()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ambient_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Stop ambient audio" else "Play ${selectedTrack.title}",
                            tint = if (isPlaying) Color.White else trackAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Track Selection Chips
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AmbientTrack.entries) { track ->
                    val active = selectedTrack == track
                    val chipAccent = when (track) {
                        AmbientTrack.RAIN -> AerovantCyan
                        AmbientTrack.WHITE_NOISE -> AerovantElectricBlue
                        AmbientTrack.LOFI_BEATS -> AerovantViolet
                        AmbientTrack.DEEP_BROWN -> AerovantEmerald
                    }
                    val icon = when (track) {
                        AmbientTrack.RAIN -> Icons.Default.WaterDrop
                        AmbientTrack.WHITE_NOISE -> Icons.Default.Air
                        AmbientTrack.LOFI_BEATS -> Icons.Default.MusicNote
                        AmbientTrack.DEEP_BROWN -> Icons.Default.Waves
                    }
                    FilterChip(
                        selected = active,
                        onClick = {
                            if (hapticsEnabled) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSelectTrack(track)
                        },
                        modifier = Modifier.testTag("ambient_track_${track.id}"),
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (active) Color.White else chipAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = track.title,
                                fontSize = 11.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = chipAccent,
                            selectedLabelColor = Color.White,
                            containerColor = colorScheme.surface,
                            labelColor = colorScheme.onSurfaceVariant
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Volume Control + Auto-Play during Focus toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                    contentDescription = "Ambient volume",
                    tint = trackAccent,
                    modifier = Modifier.size(18.dp)
                )
                Slider(
                    value = volume.coerceIn(0.05f, 1.0f),
                    onValueChange = onVolumeChange,
                    valueRange = 0.05f..1.0f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp)
                        .testTag("ambient_volume_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = trackAccent,
                        activeTrackColor = trackAccent,
                        inactiveTrackColor = colorScheme.outline.copy(alpha = 0.4f)
                    )
                )
                Text(
                    text = "${(volume * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(36.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                FilterChip(
                    selected = autoPlayOnFocus,
                    onClick = {
                        if (hapticsEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        onToggleAutoPlayOnFocus()
                    },
                    modifier = Modifier.testTag("ambient_auto_focus_chip"),
                    label = {
                        Text(
                            text = if (autoPlayOnFocus) "Auto-Focus On" else "Manual",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = trackAccent.copy(alpha = 0.22f),
                        selectedLabelColor = trackAccent,
                        containerColor = colorScheme.surface,
                        labelColor = colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

