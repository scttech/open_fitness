package com.scttech.android.kotlin.openfitness.ui.running

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.running.HeartRange
import com.scttech.android.kotlin.openfitness.domain.running.HeartRate
import com.scttech.android.kotlin.openfitness.domain.running.RunCategory
import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.InfoIcon
import kotlinx.datetime.LocalDate

@Composable
internal fun RunWorkoutRoute(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RunWorkoutViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    val editing = uiState?.editing == true
                    Text(stringResource(if (editing) R.string.run_edit_workout else R.string.run_new_workout))
                },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        val state = uiState
        if (state == null) {
            FullScreenLoading(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            RunCategory.entries.forEach { TypeChoices(it, state.draft.type, viewModel::setType) }
            state.draft.type.aboutRes?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium) }
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::setName,
                label = { Text(stringResource(R.string.run_workout_name)) },
                placeholder = { Text(stringResource(state.draft.type.labelRes)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            DraftFields(state.draft, viewModel::setDraft)
            if (state.draft.type in RunDraft.HEART_RATE_TYPES) {
                HeartRateFields(state.draft, state.maxHeartRate, viewModel::setDraft)
            }
            Card(modifier = Modifier.fillMaxWidth()) {
                // The date plays no part in how the steps read.
                val preview = RunWorkout(LocalDate(2000, 1, 1), 0, state.draft.type, state.draft.blocks())
                Text(LocalResources.current.runSteps(preview), modifier = Modifier.padding(16.dp))
            }
            Button(onClick = { viewModel.save(onDone) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.run_save_workout))
            }
        }
    }
}

/** A group's types two to a row, every button the same size. */
@Composable
internal fun TypeChoices(category: RunCategory, selected: RunType, onSelect: (RunType) -> Unit) {
    var explaining by rememberSaveable { mutableStateOf(false) }
    val name = stringResource(category.labelRes)
    if (explaining) {
        AlertDialog(
            onDismissRequest = { explaining = false },
            title = { Text(name) },
            text = { Text(stringResource(category.aboutRes), modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { explaining = false }) { Text(stringResource(R.string.ok)) } },
        )
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { explaining = true }) {
                InfoIcon(contentDescription = stringResource(R.string.run_group_info, name))
            }
        }
        category.types.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { type ->
                    FilterChip(
                        selected = type == selected,
                        onClick = { onSelect(type) },
                        label = {
                            Text(
                                stringResource(type.labelRes),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                // An odd one out keeps the width of the others.
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun DraftFields(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    if (draft.hasWarmUp) {
        MilesStepper(R.string.run_warm_up_distance, draft.warmUpMiles, 0.0..5.0) { onChange(draft.copy(warmUpMiles = it)) }
    }
    when (draft.type) {
        RunType.INTERVALS, RunType.FARTLEK, RunType.HILLS, RunType.ONE_ONES, RunType.GEAR_SHIFT, RunType.CRUISE ->
            RepeatFields(draft, onChange)
        RunType.LADDER, RunType.TRACK_5K, RunType.FOUR_TWO_FOUR, RunType.BURSTS -> Unit
        else -> DistanceFields(draft, onChange)
    }
    RecoveryFields(draft, onChange)
    if (draft.hasWarmUp) {
        MilesStepper(R.string.run_cool_down_distance, draft.coolDownMiles, 0.0..5.0) { onChange(draft.copy(coolDownMiles = it)) }
    }
    TargetPaceField(draft, onChange)
}

/** For workouts made of repeats. */
@Composable
private fun RepeatFields(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    when (draft.type) {
        RunType.INTERVALS -> {
            RepsStepper(draft, 1..30, onChange)
            RepDistanceChips(draft, onChange)
        }
        RunType.ONE_ONES -> RepsStepper(draft, 10..30, onChange)
        RunType.GEAR_SHIFT -> RepsStepper(draft, 6..10, onChange)
        RunType.CRUISE -> {
            RepsStepper(draft, 1..4, onChange)
            WorkTimeStepper(draft, 5 * 60..20 * 60 step 60, onChange)
        }
        else -> {
            RepsStepper(draft, 1..30, onChange)
            WorkTimeStepper(draft, 15..600 step 15, onChange)
        }
    }
}

/** For workouts set mainly by how far they go. */
@Composable
private fun DistanceFields(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    val setMiles = { miles: Double -> onChange(draft.copy(miles = miles)) }
    when (draft.type) {
        RunType.TEMPO -> MilesStepper(R.string.run_tempo_distance, draft.miles, 1.0..15.0, setMiles)
        RunType.OUT_AND_BACK -> MilesStepper(R.string.run_each_way_distance, draft.miles, 0.5..15.0, setMiles)
        RunType.LONG_FAST_FINISH -> {
            MilesStepper(R.string.run_distance, draft.miles, 5.0..30.0, setMiles)
            MilesStepper(R.string.run_finish_distance, draft.finishMiles, 1.0..4.0) { onChange(draft.copy(finishMiles = it)) }
        }
        else -> {
            MilesStepper(R.string.run_distance, draft.miles, 0.5..30.0, setMiles)
            AddOnFields(draft, onChange)
        }
    }
}

/** The strides or sprints added on to an easy run. */
@Composable
private fun AddOnFields(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    val times = when (draft.type) {
        RunType.STRIDES -> 20..30 step 5
        RunType.HILL_SPRINTS -> 8..12 step 2
        else -> return
    }
    RepsStepper(draft, 6..10, onChange)
    WorkTimeStepper(draft, times, onChange)
}

@Composable
private fun RepsStepper(draft: RunDraft, range: IntRange, onChange: (RunDraft) -> Unit) {
    CountStepper(R.string.run_reps, draft.reps, range) { onChange(draft.copy(reps = it)) }
}

@Composable
private fun WorkTimeStepper(draft: RunDraft, range: IntProgression, onChange: (RunDraft) -> Unit) {
    TimeStepper(R.string.run_work_time, draft.workSeconds, range) { onChange(draft.copy(workSeconds = it)) }
}

@Composable
private fun RepDistanceChips(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    Column {
        Text(stringResource(R.string.run_rep_distance), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.25, 0.5, 0.75, 1.0).forEach { miles ->
                FilterChip(
                    selected = miles == draft.repMiles,
                    onClick = { onChange(draft.copy(repMiles = miles)) },
                    label = { Text(stringResource(R.string.run_step_miles, formatMiles(miles))) },
                )
            }
        }
    }
}

@Composable
private fun RecoveryFields(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    if (draft.type in RECOVERY_TIMED) {
        TimeStepper(R.string.run_recovery_time, draft.recoverSeconds, 15..600 step 15) { onChange(draft.copy(recoverSeconds = it)) }
    }
    if (draft.canWalkRecoveries) {
        FilterChip(
            selected = draft.walkRecoveries,
            onClick = { onChange(draft.copy(walkRecoveries = !draft.walkRecoveries)) },
            label = { Text(stringResource(R.string.run_walk_recoveries)) },
        )
    }
}

@Composable
private fun TargetPaceField(draft: RunDraft, onChange: (RunDraft) -> Unit) {
    if (draft.type in EFFORT_ONLY) return
    PaceField(
        when (draft.type) {
            RunType.LONG_FAST_FINISH -> R.string.run_finish_pace
            RunType.OUT_AND_BACK -> R.string.run_return_pace
            else -> R.string.run_target_pace
        },
        draft.paceSeconds,
        onChange = { onChange(draft.copy(paceSeconds = it)) },
        onClear = { onChange(draft.copy(paceSeconds = null)) },
    )
}

/** An optional heart rate range for the easy running, started from the runner's maximum when known. */
@Composable
internal fun HeartRateFields(draft: RunDraft, max: Int?, onChange: (RunDraft) -> Unit) {
    val range = draft.heartRate
    FilterChip(
        selected = range != null,
        onClick = {
            val start = when {
                range != null -> null
                max == null -> HeartRange(120, 140)
                draft.type == RunType.RECOVERY -> HeartRate.recovery(max)
                else -> HeartRate.easy(max)
            }
            onChange(draft.copy(heartRate = start))
        },
        label = { Text(stringResource(R.string.run_heart_rate_target)) },
    )
    if (range == null) return
    Stepper(
        label = R.string.run_heart_rate_low,
        value = range.low.toString(),
        onLess = { onChange(draft.copy(heartRate = range.copy(low = range.low - 5))) }.takeIf { range.low > 80 },
        onMore = { onChange(draft.copy(heartRate = range.copy(low = range.low + 5))) }.takeIf { range.low + 5 < range.high },
    )
    Stepper(
        label = R.string.run_heart_rate_high,
        value = range.high.toString(),
        onLess = { onChange(draft.copy(heartRate = range.copy(high = range.high - 5))) }.takeIf { range.high - 5 > range.low },
        onMore = { onChange(draft.copy(heartRate = range.copy(high = range.high + 5))) }.takeIf { range.high < 220 },
    )
    Text(stringResource(R.string.run_heart_rate_replaces_pace), style = MaterialTheme.typography.bodySmall)
}

private val RECOVERY_TIMED = setOf(
    RunType.INTERVALS, RunType.FARTLEK, RunType.HILLS, RunType.STRIDES, RunType.HILL_SPRINTS, RunType.CRUISE,
)

/** Workouts run by feel, with no pace to set. */
private val EFFORT_ONLY = setOf(
    RunType.FARTLEK, RunType.HILLS, RunType.ONE_ONES, RunType.GEAR_SHIFT, RunType.LADDER, RunType.FOUR_TWO_FOUR, RunType.BURSTS,
)

@Composable
private fun MilesStepper(label: Int, miles: Double, range: ClosedFloatingPointRange<Double>, onChange: (Double) -> Unit) {
    Stepper(
        label = label,
        value = stringResource(R.string.run_step_miles, formatMiles(miles)),
        onLess = { onChange(miles - 0.5) }.takeIf { miles > range.start },
        onMore = { onChange(miles + 0.5) }.takeIf { miles < range.endInclusive },
    )
}

@Composable
private fun CountStepper(label: Int, count: Int, range: IntRange, onChange: (Int) -> Unit) {
    Stepper(
        label = label,
        value = count.toString(),
        onLess = { onChange(count - 1) }.takeIf { count > range.first },
        onMore = { onChange(count + 1) }.takeIf { count < range.last },
    )
}

@Composable
private fun TimeStepper(label: Int, seconds: Int, range: IntProgression, onChange: (Int) -> Unit) {
    Stepper(
        label = label,
        value = RunSetupForm.formatTime(seconds),
        onLess = { onChange(seconds - range.step) }.takeIf { seconds > range.first },
        onMore = { onChange(seconds + range.step) }.takeIf { seconds < range.last },
    )
}

/** A value changed with − and +; a null action disables that button. */
@Composable
private fun Stepper(label: Int, value: String, onLess: (() -> Unit)?, onMore: (() -> Unit)?) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        IconButton(onClick = { onLess?.invoke() }, enabled = onLess != null) {
            Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.run_less, stringResource(label)))
        }
        Text(value, style = MaterialTheme.typography.titleMedium)
        IconButton(onClick = { onMore?.invoke() }, enabled = onMore != null) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.run_more, stringResource(label)))
        }
    }
}
