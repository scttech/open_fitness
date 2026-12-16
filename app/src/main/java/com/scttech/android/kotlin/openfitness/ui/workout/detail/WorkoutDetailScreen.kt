package com.scttech.android.kotlin.openfitness.ui.workout.detail

import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyleConfig
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import java.text.NumberFormat

@Composable
internal fun WorkoutDetailRoute(
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    onScheduleClick: (Long) -> Unit,
    onExerciseClick: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.deleted.collect { onDeleted() }
    }

    WorkoutDetailScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onEditClick = onEditClick,
        onStartSession = onStartSession,
        onScheduleClick = onScheduleClick,
        onExerciseClick = onExerciseClick,
        onDeleteClick = viewModel::deleteWorkout,
        modifier = modifier,
    )
}

@Composable
internal fun WorkoutDetailScreen(
    uiState: WorkoutDetailUiState,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    onScheduleClick: (Long) -> Unit,
    onExerciseClick: (Long) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.workout)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (uiState is WorkoutDetailUiState.Success) {
                        IconButton(onClick = { onScheduleClick(uiState.workout.id) }) {
                            Icon(Icons.Filled.CalendarMonth, contentDescription = stringResource(R.string.schedule))
                        }
                        IconButton(onClick = { onEditClick(uiState.workout.id) }) {
                            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.edit))
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            WorkoutDetailUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            WorkoutDetailUiState.NotFound -> FullScreenLoading(Modifier.padding(padding))
            is WorkoutDetailUiState.Success -> {
                val workout = uiState.workout
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(workout.style.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(workout.name, style = MaterialTheme.typography.headlineSmall)

                    HorizontalDivider()

                    Text(stringResource(R.string.plan), style = MaterialTheme.typography.titleLarge)
                    Text(styleSummary(workout, LocalWeightUnit.current), style = MaterialTheme.typography.bodyLarge)

                    HorizontalDivider()

                    Text(stringResource(R.string.exercises), style = MaterialTheme.typography.titleLarge)
                    workout.exercises.sortedBy { it.order }.forEach { exercise ->
                        val text = exerciseLine(exercise, LocalWeightUnit.current)
                        val exerciseId = exercise.exerciseId
                        if (exerciseId != null) {
                            Text(
                                text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onExerciseClick(exerciseId) },
                            )
                        } else {
                            Text(text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    if (workout.notes.isNotBlank()) {
                        HorizontalDivider()
                        Text(stringResource(R.string.notes), style = MaterialTheme.typography.titleLarge)
                        Text(workout.notes, style = MaterialTheme.typography.bodyLarge)
                    }

                    Button(
                        onClick = { onStartSession(workout.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text(stringResource(R.string.start_session))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.delete_workout_title),
            text = stringResource(R.string.cannot_be_undone),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                showDeleteConfirm = false
                onDeleteClick()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

/** "• Goblet Squat (3 sets, 10 reps, 16 kg)", or just "• Goblet Squat" without targets. */
@Composable
@ReadOnlyComposable
internal fun exerciseLine(
    exercise: com.scttech.android.kotlin.openfitness.domain.model.WorkoutExercise,
    unit: WeightUnit,
): String {
    val parts = buildList {
        exercise.targetSets?.let { add(pluralStringResource(R.plurals.sets_count, it, it)) }
        exercise.targetReps?.let { add(pluralStringResource(R.plurals.reps_count, it, it)) }
        exercise.targetWeightKg?.let { add(unit.format(it)) }
        exercise.targetDurationSeconds?.let { add(stringResource(R.string.seconds_short, it)) }
        val distanceFormat = NumberFormat.getNumberInstance(currentLocale()).apply { maximumFractionDigits = 1 }
        exercise.targetDistanceMeters?.let { add(stringResource(R.string.meters_short, distanceFormat.format(it))) }
    }
    val name = if (exercise.isRest) stringResource(R.string.rest) else exercise.name
    return if (parts.isEmpty()) {
        stringResource(R.string.exercise_bullet, name)
    } else {
        stringResource(R.string.exercise_bullet_with_detail, name, parts.joinToString(stringResource(R.string.list_separator)))
    }
}

@Composable
@ReadOnlyComposable
internal fun styleSummary(workout: Workout, unit: WeightUnit): String {
    val parts: List<String> = when (val config = workout.styleConfig) {
        is WorkoutStyleConfig.Tabata -> tabataSummary(config)
        is WorkoutStyleConfig.GreaseTheGroove -> greaseTheGrooveSummary(config)
        is WorkoutStyleConfig.Pyramid -> pyramidSummary(config)
        is WorkoutStyleConfig.Density -> densitySummary(config)
        is WorkoutStyleConfig.StepLoading -> stepLoadingSummary(config, unit)
        is WorkoutStyleConfig.Emom -> emomSummary(config)
        is WorkoutStyleConfig.FollowAlong -> followAlongSummary(workout)
    }
    return parts.joinToString(stringResource(R.string.list_separator))
}

@Composable
@ReadOnlyComposable
private fun tabataSummary(config: WorkoutStyleConfig.Tabata): List<String> = buildList {
    add(
        stringResource(
            R.string.tabata_summary,
            config.workSeconds,
            config.restSeconds,
            pluralStringResource(R.plurals.rounds_count, config.roundsPerCycle, config.roundsPerCycle),
        ),
    )
    if (config.roundsPerCycle > 1) add(stringResource(R.string.tabata_between_rounds, config.restBetweenCyclesSeconds))
    if (config.cycles > 1) add(pluralStringResource(R.plurals.cycles_count, config.cycles, config.cycles))
    if (config.countdownSoundEnabled) add(stringResource(R.string.countdown_sound))
}

@Composable
@ReadOnlyComposable
private fun greaseTheGrooveSummary(config: WorkoutStyleConfig.GreaseTheGroove): List<String> = listOf(
    stringResource(
        R.string.gtg_summary,
        pluralStringResource(R.plurals.reps_count, config.repsPerSet, config.repsPerSet),
        pluralStringResource(R.plurals.sets_per_day, config.targetSetsPerDay, config.targetSetsPerDay),
        pluralStringResource(R.plurals.minutes_count, config.minRestMinutesBetweenSets, config.minRestMinutesBetweenSets),
        pluralStringResource(R.plurals.reps_per_day, config.dailyTargetReps, config.dailyTargetReps),
    ),
)

@Composable
@ReadOnlyComposable
private fun pyramidSummary(config: WorkoutStyleConfig.Pyramid): List<String> = listOf(
    stringResource(R.string.pyramid_summary, stringResource(config.direction.labelRes), config.repScheme().joinToString("-")),
)

@Composable
@ReadOnlyComposable
private fun densitySummary(config: WorkoutStyleConfig.Density): List<String> = listOfNotNull(
    pluralStringResource(R.plurals.density_summary, config.durationMinutes, config.durationMinutes),
    config.targetRounds?.let { stringResource(R.string.density_target, pluralStringResource(R.plurals.rounds_count, it, it)) },
)

@Composable
@ReadOnlyComposable
private fun stepLoadingSummary(config: WorkoutStyleConfig.StepLoading, unit: WeightUnit): List<String> = listOfNotNull(
    stringResource(
        R.string.step_loading_summary,
        pluralStringResource(R.plurals.sets_count, config.setCount, config.setCount),
        pluralStringResource(R.plurals.reps_count, config.repsPerSet, config.repsPerSet),
        unit.format(config.startWeightKg),
        unit.format(config.stepWeightKg),
    ),
    config.deloadEverySessions?.let { pluralStringResource(R.plurals.deload_every, it, it) },
)

@Composable
@ReadOnlyComposable
private fun emomSummary(config: WorkoutStyleConfig.Emom): List<String> = listOf(
    stringResource(
        R.string.emom_summary,
        pluralStringResource(R.plurals.rounds_count, config.rounds, config.rounds),
        pluralStringResource(R.plurals.reps_count, config.repGoal, config.repGoal),
        config.restBetweenRoundsSeconds,
    ),
)

@Composable
@ReadOnlyComposable
private fun followAlongSummary(workout: Workout): List<String> {
    val workCount = workout.exercises.count { !it.isRest }
    val restCount = workout.exercises.count { it.isRest }
    val totalMinutes = (workout.exercises.sumOf { it.targetDurationSeconds ?: 0 } + 59) / 60
    return listOfNotNull(
        pluralStringResource(R.plurals.exercises_count, workCount, workCount),
        if (restCount > 0) pluralStringResource(R.plurals.rest_breaks_count, restCount, restCount) else null,
        stringResource(R.string.approx_minutes_total, totalMinutes),
    )
}
