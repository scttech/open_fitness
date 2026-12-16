package com.scttech.android.kotlin.openfitness.ui.common.timer

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.animation.ExerciseAnimationFor
import com.scttech.android.kotlin.openfitness.ui.common.asString
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale

private val TIMER_ANIMATION_HEIGHT: Dp = 200.dp

/**
 * Shared countdown UI for any phase-based workout/program timer (Tabata, program/set rest, ...).
 * Colors by [TimerPhase.kind] so work and rest phases are visually distinct.
 */
@Composable
fun PhaseTimerDisplay(
    state: PhaseTimerState,
    workColor: Color,
    restColor: Color,
    onPauseResume: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
    skipLabel: String = stringResource(R.string.skip),
    onExerciseClick: ((Long) -> Unit)? = null,
    /** Label shown under "Coming up...". Defaults to the next phase in [state]; pass an override for single-phase (rest-only) timers, where the next thing isn't another phase. */
    comingUpLabel: String? = state.nextPhase?.label?.asString(),
) {
    val phase = state.currentPhase ?: return
    val color = when (phase.kind) {
        TimerPhaseKind.WORK -> workColor
        TimerPhaseKind.REST -> restColor
    }
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PhaseTitle(phase, color, onExerciseClick)
        phase.subtitle?.let { subtitle ->
            Spacer(Modifier.height(4.dp))
            Text(subtitle.asString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // Work shows the exercise being done; a rest previews the one coming next, which also keeps the layout steady.
        val demonstrated = if (phase.kind == TimerPhaseKind.WORK) phase else state.nextPhase?.takeIf { it.kind == TimerPhaseKind.WORK }
        if (demonstrated != null) {
            Spacer(Modifier.height(8.dp))
            ExerciseAnimationFor(
                exerciseId = demonstrated.exerciseId,
                exerciseName = demonstrated.label.asString(),
                modifier = Modifier.fillMaxWidth().height(TIMER_ANIMATION_HEIGHT),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(state.secondsRemaining.toString(), fontSize = 96.sp, fontWeight = FontWeight.Bold, color = color)
        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { state.progress },
            modifier = Modifier.fillMaxWidth(),
            color = color,
        )
        ComingUp(comingUpLabel)
        Spacer(Modifier.height(24.dp))
        TimerControls(state, onPauseResume, onSkip, skipLabel)
    }
}

/** The phase's name, which opens its exercise when it has one. */
@Composable
private fun PhaseTitle(phase: TimerPhase, color: Color, onExerciseClick: ((Long) -> Unit)?) {
    val exerciseId = phase.exerciseId
    Text(
        phase.label.asString().uppercase(currentLocale()),
        style = MaterialTheme.typography.headlineLarge,
        color = color,
        modifier = if (exerciseId != null && onExerciseClick != null) {
            Modifier.clickable { onExerciseClick(exerciseId) }
        } else {
            Modifier
        },
    )
}

@Composable
private fun ComingUp(label: String?) {
    if (label == null) return
    Spacer(Modifier.height(16.dp))
    Text(stringResource(R.string.coming_up), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(label, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TimerControls(state: PhaseTimerState, onPauseResume: () -> Unit, onSkip: () -> Unit, skipLabel: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val runButtonLabel = when {
            !state.hasStarted -> stringResource(R.string.start)
            state.isRunning -> stringResource(R.string.pause)
            else -> stringResource(R.string.resume)
        }
        FilledTonalButton(onClick = onPauseResume) {
            Icon(if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(runButtonLabel)
        }
        OutlinedButton(onClick = onSkip) {
            Icon(Icons.Filled.SkipNext, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(skipLabel)
        }
    }
}
