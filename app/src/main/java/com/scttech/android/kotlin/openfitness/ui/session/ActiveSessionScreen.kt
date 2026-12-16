package com.scttech.android.kotlin.openfitness.ui.session

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.ui.common.animation.ExerciseAnimationFor
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutExercise
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecord
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import com.scttech.android.kotlin.openfitness.ui.common.NewPersonalRecords
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.KeepScreenOn
import com.scttech.android.kotlin.openfitness.ui.common.asString
import com.scttech.android.kotlin.openfitness.ui.common.timer.PhaseTimerDisplay
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerColorPrefs
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerPhaseKind
import com.scttech.android.kotlin.openfitness.domain.model.PerformedSet
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit

@Composable
internal fun ActiveSessionRoute(
    onBackClick: () -> Unit,
    onFinished: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveSessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timerColors by viewModel.timerColors.collectAsStateWithLifecycle()

    KeepScreenOn()

    // Every session type shows its own completion screen (with a Done button) instead of
    // auto-navigating away, so the user actually sees the motivational message before leaving.
    ActiveSessionScreen(
        uiState = uiState,
        timerColors = timerColors,
        onBackClick = onBackClick,
        actions = ActiveSessionActions(
            tabata = TabataActions(
                onToggleRunning = viewModel::toggleTabataRunning,
                onSkip = viewModel::skipTabataPhase,
            ),
            density = DensityActions(
                onToggleRunning = viewModel::toggleDensityRunning,
                onIncrementRounds = viewModel::incrementDensityRounds,
                onFinish = viewModel::finishDensity,
            ),
            setLogging = SetLoggingActions(
                onRepsInputChange = viewModel::updateRepsInput,
                onWeightInputChange = viewModel::updateWeightInput,
                onLogSet = viewModel::logSet,
                onFinish = viewModel::finishSetLoggingSession,
                onToggleRestRunning = viewModel::toggleRestRunning,
                onSkipRest = viewModel::skipRest,
            ),
            emom = EmomActions(
                onToggleRunning = viewModel::toggleEmomRunning,
                onSkip = viewModel::skipEmomPhase,
            ),
            followAlong = FollowAlongActions(
                onToggleRunning = viewModel::toggleFollowAlongRunning,
                onSkip = viewModel::skipFollowAlongPhase,
            ),
            onDone = onFinished,
            onExerciseClick = onExerciseClick,
        ),
        modifier = modifier,
    )
}

@Composable
internal fun ActiveSessionScreen(
    uiState: ActiveSessionUiState,
    timerColors: TimerColorPrefs,
    onBackClick: () -> Unit,
    actions: ActiveSessionActions,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(sessionTitle(uiState)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            ActiveSessionUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is ActiveSessionUiState.TabataSession -> TabataSessionContent(
                uiState,
                timerColors,
                actions.tabata,
                actions.onDone,
                actions.onExerciseClick,
                Modifier.padding(padding),
            )
            is ActiveSessionUiState.DensitySession -> DensitySessionContent(
                uiState,
                actions.density,
                actions.onDone,
                actions.onExerciseClick,
                Modifier.padding(padding),
            )
            is ActiveSessionUiState.SetLoggingSession -> SetLoggingSessionContent(
                uiState,
                timerColors,
                actions.setLogging,
                actions.onDone,
                actions.onExerciseClick,
                Modifier.padding(padding),
            )
            is ActiveSessionUiState.EmomSession -> EmomSessionContent(
                uiState,
                timerColors,
                actions.emom,
                actions.onDone,
                actions.onExerciseClick,
                Modifier.padding(padding),
            )
            is ActiveSessionUiState.FollowAlongSession -> FollowAlongSessionContent(
                uiState,
                timerColors,
                actions.followAlong,
                actions.onDone,
                actions.onExerciseClick,
                Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun sessionTitle(uiState: ActiveSessionUiState): String = when (uiState) {
    is ActiveSessionUiState.TabataSession -> uiState.workoutName
    is ActiveSessionUiState.DensitySession -> uiState.workoutName
    is ActiveSessionUiState.SetLoggingSession -> uiState.workoutName
    is ActiveSessionUiState.EmomSession -> uiState.workoutName
    is ActiveSessionUiState.FollowAlongSession -> uiState.workoutName
    ActiveSessionUiState.Loading -> stringResource(R.string.session)
}

@Composable
private fun TabataSessionContent(
    state: ActiveSessionUiState.TabataSession,
    timerColors: TimerColorPrefs,
    actions: TabataActions,
    onDone: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isFinished) {
        val workIntervals = state.timerState.phases.count { it.kind == TimerPhaseKind.WORK }
        SessionCompleteContent(
            message = state.completionMessage?.asString().orEmpty(),
            summary = pluralStringResource(R.plurals.intervals_completed, workIntervals, workIntervals),
            onDone = onDone,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PhaseTimerDisplay(
            state = state.timerState,
            workColor = timerColors.workColor,
            restColor = timerColors.restColor,
            onPauseResume = actions.onToggleRunning,
            onSkip = actions.onSkip,
            onExerciseClick = onExerciseClick,
        )
    }
}

@Composable
private fun EmomSessionContent(
    state: ActiveSessionUiState.EmomSession,
    timerColors: TimerColorPrefs,
    actions: EmomActions,
    onDone: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isFinished) {
        SessionCompleteContent(
            message = state.completionMessage?.asString().orEmpty(),
            summary = pluralStringResource(R.plurals.rounds_completed_sentence, state.config.rounds, state.config.rounds),
            onDone = onDone,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.rep_goal, state.config.repGoal), color = MaterialTheme.colorScheme.onSurfaceVariant)
        PhaseTimerDisplay(
            state = state.timerState,
            workColor = timerColors.workColor,
            restColor = timerColors.restColor,
            onPauseResume = actions.onToggleRunning,
            onSkip = actions.onSkip,
            onExerciseClick = onExerciseClick,
        )
    }
}

@Composable
private fun FollowAlongSessionContent(
    state: ActiveSessionUiState.FollowAlongSession,
    timerColors: TimerColorPrefs,
    actions: FollowAlongActions,
    onDone: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isFinished) {
        val completed = state.timerState.phases.count { it.kind == TimerPhaseKind.WORK }
        SessionCompleteContent(
            message = state.completionMessage?.asString().orEmpty(),
            summary = pluralStringResource(R.plurals.exercises_completed_sentence, completed, completed),
            onDone = onDone,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        PhaseTimerDisplay(
            state = state.timerState,
            workColor = timerColors.workColor,
            restColor = timerColors.restColor,
            onPauseResume = actions.onToggleRunning,
            onSkip = actions.onSkip,
            onExerciseClick = onExerciseClick,
        )
    }
}

@Composable
private fun DensitySessionContent(
    state: ActiveSessionUiState.DensitySession,
    actions: DensityActions,
    onDone: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isFinished) {
        SessionCompleteContent(
            message = state.completionMessage?.asString().orEmpty(),
            summary = pluralStringResource(
                R.plurals.rounds_in_elapsed,
                state.roundsCompleted,
                state.roundsCompleted,
                formatElapsed(state.elapsedSeconds),
            ),
            onDone = onDone,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.target_minutes, state.config.durationMinutes), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(8.dp))
        Text(formatElapsed(state.elapsedSeconds), fontSize = 64.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        DensityExerciseList(exercises = state.exercises, onExerciseClick = onExerciseClick)
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.rounds_completed_count, state.roundsCompleted), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Button(onClick = actions.onIncrementRounds) { Text(stringResource(R.string.add_one_round)) }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FilledTonalButton(onClick = actions.onToggleRunning) {
                Icon(if (state.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (state.isRunning) R.string.pause else R.string.start))
            }
            OutlinedButton(onClick = actions.onFinish) { Text(stringResource(R.string.finish)) }
        }
    }
}

/** "Exercises: A, B, C" with each name individually tappable when it links into the exercise library. */
@Composable
private fun DensityExerciseList(
    exercises: List<WorkoutExercise>,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier) {
        Text(stringResource(R.string.exercises_prefix), color = MaterialTheme.colorScheme.onSurfaceVariant)
        exercises.forEachIndexed { index, exercise ->
            val exerciseId = exercise.exerciseId
            Text(
                exercise.name + if (index < exercises.lastIndex) stringResource(R.string.list_separator) else "",
                color = if (exerciseId != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = if (exerciseId != null) Modifier.clickable { onExerciseClick(exerciseId) } else Modifier,
            )
        }
    }
}

@Composable
private fun SetLoggingSessionContent(
    state: ActiveSessionUiState.SetLoggingSession,
    timerColors: TimerColorPrefs,
    actions: SetLoggingActions,
    onDone: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isFinished) {
        val setsLogged = state.loggedSets.size
        SessionCompleteContent(
            message = state.completionMessage?.asString().orEmpty(),
            summary = pluralStringResource(R.plurals.sets_logged, setsLogged, setsLogged),
            onDone = onDone,
            modifier = modifier,
            newRecords = state.newRecords,
        )
        return
    }

    val restTimerState = state.restTimerState
    if (restTimerState != null) {
        Column(modifier = modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            PhaseTimerDisplay(
                state = restTimerState,
                workColor = timerColors.workColor,
                restColor = timerColors.restColor,
                onPauseResume = actions.onToggleRestRunning,
                onSkip = actions.onSkipRest,
                skipLabel = stringResource(R.string.skip_rest),
                comingUpLabel = state.exerciseName,
            )
        }
        return
    }

    val totalSets = state.totalSets
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        val exerciseId = state.exerciseId
        Text(
            state.exerciseName,
            style = MaterialTheme.typography.headlineSmall,
            color = if (exerciseId != null) MaterialTheme.colorScheme.primary else Color.Unspecified,
            modifier = if (exerciseId != null) Modifier.clickable { onExerciseClick(exerciseId) } else Modifier,
        )
        ExerciseAnimationFor(
            exerciseId = exerciseId,
            exerciseName = state.exerciseName,
            modifier = Modifier.fillMaxWidth().height(180.dp),
        )
        Text(state.targetDescription.asString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        val weightUnit = LocalWeightUnit.current
        if (totalSets != null) {
            Text(stringResource(R.string.set_of_total, state.loggedSets.size + 1, totalSets), style = MaterialTheme.typography.labelLarge)
        }

        SetEntryFields(state, actions)

        Text(stringResource(R.string.logged_sets), style = MaterialTheme.typography.titleLarge)
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.loggedSets) { set -> LoggedSetRow(set, weightUnit) }
        }

        OutlinedButton(onClick = actions.onFinish, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.finish_session))
        }
    }
}

@Composable
private fun SetEntryFields(state: ActiveSessionUiState.SetLoggingSession, actions: SetLoggingActions) {
    val totalSets = state.totalSets
    val weightUnit = LocalWeightUnit.current
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.repsInput,
            onValueChange = actions.onRepsInputChange,
            label = { Text(stringResource(R.string.reps)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
        OutlinedTextField(
            value = state.weightInput,
            onValueChange = actions.onWeightInputChange,
            label = { Text(stringResource(R.string.weight_optional, weightUnit.label)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
    }

    Button(onClick = actions.onLogSet, modifier = Modifier.fillMaxWidth()) {
        Text(
            if (totalSets != null && state.loggedSets.size + 1 >= totalSets) {
                stringResource(R.string.log_final_set)
            } else {
                stringResource(R.string.log_set_number, state.loggedSets.size + 1)
            },
        )
    }
}

@Composable
private fun LoggedSetRow(set: PerformedSet, weightUnit: WeightUnit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.set_number, set.setIndex + 1))
            val reps = set.reps?.let { pluralStringResource(R.plurals.reps_count, it, it) }
            val weight = set.weightKg?.let { weightUnit.format(it) }
            Text(
                when {
                    reps != null && weight != null -> stringResource(R.string.dot_separated, reps, weight)
                    else -> reps ?: weight.orEmpty()
                },
            )
        }
    }
}

@Composable
private fun SessionCompleteContent(
    message: String,
    summary: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    newRecords: List<PersonalRecord> = emptyList(),
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.session_complete), style = MaterialTheme.typography.headlineSmall)
        Text(
            summary,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            message,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp, bottom = 32.dp),
        )
        NewPersonalRecords(newRecords, LocalWeightUnit.current, Modifier.padding(bottom = 32.dp))
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.done))
        }
    }
}

private fun formatElapsed(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
