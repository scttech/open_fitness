package com.scttech.android.kotlin.openfitness.ui.workout.builder

import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyleConfig
import com.scttech.android.kotlin.openfitness.ui.common.ExercisePickerDialog
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.RestGuidanceDialog
import com.scttech.android.kotlin.openfitness.ui.common.SetsRepsGuidanceDialog
import com.scttech.android.kotlin.openfitness.ui.common.asString
import com.scttech.android.kotlin.openfitness.ui.common.descriptionRes
import com.scttech.android.kotlin.openfitness.ui.common.labelRes

@Composable
internal fun WorkoutBuilderRoute(
    onBackClick: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutBuilderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        if (uiState is WorkoutBuilderUiState.Loaded && (uiState as WorkoutBuilderUiState.Loaded).saved) {
            onSaved()
        }
    }

    WorkoutBuilderScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onNameChange = viewModel::updateName,
        onNotesChange = viewModel::updateNotes,
        onFieldsChange = viewModel::updateFields,
        onPickCircuitExercise = viewModel::pickCircuitExercise,
        onAddCircuitExercise = viewModel::addCircuitExercise,
        onRemoveCircuitExercise = viewModel::removeCircuitExercise,
        onPickFollowAlongExercise = viewModel::pickFollowAlongExercise,
        onAddFollowAlongExercise = viewModel::addFollowAlongExercise,
        onAddFollowAlongRest = viewModel::addFollowAlongRest,
        onUpdateFollowAlongSeconds = viewModel::updateFollowAlongSeconds,
        onRemoveFollowAlongStep = viewModel::removeFollowAlongStep,
        onSave = viewModel::save,
        modifier = modifier,
    )
}

@Composable
internal fun WorkoutBuilderScreen(
    uiState: WorkoutBuilderUiState,
    onBackClick: () -> Unit,
    onNameChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onFieldsChange: (StyleFormFields) -> Unit,
    onPickCircuitExercise: (Int, String, Long?) -> Unit,
    onAddCircuitExercise: () -> Unit,
    onRemoveCircuitExercise: (Int) -> Unit,
    onPickFollowAlongExercise: (Int, String, Long?) -> Unit,
    onAddFollowAlongExercise: () -> Unit,
    onAddFollowAlongRest: () -> Unit,
    onUpdateFollowAlongSeconds: (Int, String) -> Unit,
    onRemoveFollowAlongStep: (Int) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    val isEditing = uiState is WorkoutBuilderUiState.Loaded && !uiState.isNew
                    Text(stringResource(if (isEditing) R.string.edit_workout else R.string.new_workout_title))
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (uiState is WorkoutBuilderUiState.Loaded) {
                        TextButton(onClick = onSave, enabled = uiState.canSave) { Text(stringResource(R.string.save)) }
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            WorkoutBuilderUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is WorkoutBuilderUiState.Loaded -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(stringResource(uiState.style.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(uiState.style.descriptionRes), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = onNameChange,
                        label = { Text(stringResource(R.string.workout_name)) },
                        isError = uiState.nameError != null,
                        supportingText = uiState.nameError?.let { error -> { Text(error.asString()) } },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )

                    HorizontalDivider()

                    StyleFieldsForm(
                        fields = uiState.fields,
                        circuitExercises = uiState.circuitExercises,
                        usesCircuitExercises = uiState.usesCircuitExercises,
                        followAlongSteps = uiState.followAlongSteps,
                        usesFollowAlongSteps = uiState.usesFollowAlongSteps,
                        onFieldsChange = onFieldsChange,
                        onPickCircuitExercise = onPickCircuitExercise,
                        onAddCircuitExercise = onAddCircuitExercise,
                        onRemoveCircuitExercise = onRemoveCircuitExercise,
                        onPickFollowAlongExercise = onPickFollowAlongExercise,
                        onAddFollowAlongExercise = onAddFollowAlongExercise,
                        onAddFollowAlongRest = onAddFollowAlongRest,
                        onUpdateFollowAlongSeconds = onUpdateFollowAlongSeconds,
                        onRemoveFollowAlongStep = onRemoveFollowAlongStep,
                    )

                    HorizontalDivider()

                    OutlinedTextField(
                        value = uiState.notes,
                        onValueChange = onNotesChange,
                        label = { Text(stringResource(R.string.notes_optional)) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                    )

                    Button(onClick = onSave, enabled = uiState.canSave, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.save_workout))
                    }
                }
            }
        }
    }
}

@Composable
private fun StyleFieldsForm(
    fields: StyleFormFields,
    circuitExercises: List<CircuitExerciseField>,
    usesCircuitExercises: Boolean,
    followAlongSteps: List<FollowAlongStepField>,
    usesFollowAlongSteps: Boolean,
    onFieldsChange: (StyleFormFields) -> Unit,
    onPickCircuitExercise: (Int, String, Long?) -> Unit,
    onAddCircuitExercise: () -> Unit,
    onRemoveCircuitExercise: (Int) -> Unit,
    onPickFollowAlongExercise: (Int, String, Long?) -> Unit,
    onAddFollowAlongExercise: () -> Unit,
    onAddFollowAlongRest: () -> Unit,
    onUpdateFollowAlongSeconds: (Int, String) -> Unit,
    onRemoveFollowAlongStep: (Int) -> Unit,
) {
    val numberOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    val decimalOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    var showExercisePicker by remember { mutableStateOf(false) }
    var circuitPickerIndex by remember { mutableStateOf<Int?>(null) }
    var followAlongPickerIndex by remember { mutableStateOf<Int?>(null) }
    var showRestGuidance by remember { mutableStateOf(false) }
    var showSetsRepsGuidance by remember { mutableStateOf(false) }

    when (fields) {
        is StyleFormFields.TabataFields -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.field_work_sec), fields.workSeconds, Modifier.weight(1f)) { onFieldsChange(fields.copy(workSeconds = it)) }
                NumberField(
                    stringResource(R.string.field_rest_sec),
                    fields.restSeconds,
                    Modifier.weight(1f),
                    onHelpClick = { showRestGuidance = true },
                    helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
                ) { onFieldsChange(fields.copy(restSeconds = it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.field_rounds_per_cycle), fields.roundsPerCycle, Modifier.weight(1f)) { onFieldsChange(fields.copy(roundsPerCycle = it)) }
                NumberField(stringResource(R.string.field_cycles), fields.cycles, Modifier.weight(1f)) { onFieldsChange(fields.copy(cycles = it)) }
            }
            NumberField(
                stringResource(R.string.field_rest_between_cycles_sec),
                fields.restBetweenCyclesSeconds,
                Modifier.fillMaxWidth(),
                onHelpClick = { showRestGuidance = true },
                helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
            ) {
                onFieldsChange(fields.copy(restBetweenCyclesSeconds = it))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.countdown_sound_at_10s))
                Switch(
                    checked = fields.countdownSoundEnabled,
                    onCheckedChange = { onFieldsChange(fields.copy(countdownSoundEnabled = it)) },
                )
            }
        }
        is StyleFormFields.GtgFields -> {
            ExerciseNameField(
                name = fields.exerciseName,
                onPickClick = { showExercisePicker = true },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(
                    stringResource(R.string.field_reps_per_set),
                    fields.repsPerSet,
                    Modifier.weight(1f),
                    onHelpClick = { showSetsRepsGuidance = true },
                    helpContentDescription = stringResource(R.string.how_many_sets_and_reps),
                ) { onFieldsChange(fields.copy(repsPerSet = it)) }
                NumberField(stringResource(R.string.field_sets_per_day), fields.targetSetsPerDay, Modifier.weight(1f)) { onFieldsChange(fields.copy(targetSetsPerDay = it)) }
            }
            NumberField(
                stringResource(R.string.field_min_rest_between_sets_min),
                fields.minRestMinutesBetweenSets,
                Modifier.fillMaxWidth(),
                onHelpClick = { showRestGuidance = true },
                helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
            ) {
                onFieldsChange(fields.copy(minRestMinutesBetweenSets = it))
            }
        }
        is StyleFormFields.PyramidFields -> {
            ExerciseNameField(
                name = fields.exerciseName,
                onPickClick = { showExercisePicker = true },
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                WorkoutStyleConfig.PyramidDirection.entries.forEachIndexed { index, direction ->
                    SegmentedButton(
                        selected = fields.direction == direction,
                        onClick = { onFieldsChange(fields.copy(direction = direction)) },
                        shape = SegmentedButtonDefaults.itemShape(index, WorkoutStyleConfig.PyramidDirection.entries.size),
                    ) {
                        Text(stringResource(direction.labelRes))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(
                    stringResource(R.string.field_start_reps),
                    fields.startReps,
                    Modifier.weight(1f),
                    onHelpClick = { showSetsRepsGuidance = true },
                    helpContentDescription = stringResource(R.string.how_many_sets_and_reps),
                ) { onFieldsChange(fields.copy(startReps = it)) }
                NumberField(stringResource(R.string.field_step), fields.stepReps, Modifier.weight(1f)) { onFieldsChange(fields.copy(stepReps = it)) }
                NumberField(stringResource(R.string.field_peak_reps), fields.peakReps, Modifier.weight(1f)) { onFieldsChange(fields.copy(peakReps = it)) }
            }
            NumberField(
                stringResource(R.string.field_rest_between_sets_sec),
                fields.restSeconds,
                Modifier.fillMaxWidth(),
                onHelpClick = { showRestGuidance = true },
                helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
            ) {
                onFieldsChange(fields.copy(restSeconds = it))
            }
        }
        is StyleFormFields.DensityFields -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.field_duration_min), fields.durationMinutes, Modifier.weight(1f)) { onFieldsChange(fields.copy(durationMinutes = it)) }
                NumberField(stringResource(R.string.field_target_rounds_optional), fields.targetRounds, Modifier.weight(1f)) { onFieldsChange(fields.copy(targetRounds = it)) }
            }
        }
        is StyleFormFields.StepLoadingFields -> {
            ExerciseNameField(
                name = fields.exerciseName,
                onPickClick = { showExercisePicker = true },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fields.startWeight,
                    onValueChange = { onFieldsChange(fields.copy(startWeight = it)) },
                    label = { Text(stringResource(R.string.field_start_weight, LocalWeightUnit.current.label)) },
                    keyboardOptions = decimalOptions,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = fields.stepWeight,
                    onValueChange = { onFieldsChange(fields.copy(stepWeight = it)) },
                    label = { Text(stringResource(R.string.field_step_weight, LocalWeightUnit.current.label)) },
                    keyboardOptions = decimalOptions,
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(stringResource(R.string.field_sets), fields.setCount, Modifier.weight(1f)) { onFieldsChange(fields.copy(setCount = it)) }
                NumberField(
                    stringResource(R.string.field_reps_per_set),
                    fields.repsPerSet,
                    Modifier.weight(1f),
                    onHelpClick = { showSetsRepsGuidance = true },
                    helpContentDescription = stringResource(R.string.how_many_sets_and_reps),
                ) { onFieldsChange(fields.copy(repsPerSet = it)) }
            }
            NumberField(
                stringResource(R.string.field_rest_between_sets_sec),
                fields.restSeconds,
                Modifier.fillMaxWidth(),
                onHelpClick = { showRestGuidance = true },
                helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
            ) {
                onFieldsChange(fields.copy(restSeconds = it))
            }
            NumberField(stringResource(R.string.field_deload_every_optional), fields.deloadEverySessions, Modifier.fillMaxWidth()) {
                onFieldsChange(fields.copy(deloadEverySessions = it))
            }
        }
        is StyleFormFields.EmomFields -> {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(
                    stringResource(R.string.field_rep_goal),
                    fields.repGoal,
                    Modifier.weight(1f),
                    onHelpClick = { showSetsRepsGuidance = true },
                    helpContentDescription = stringResource(R.string.how_many_sets_and_reps),
                ) { onFieldsChange(fields.copy(repGoal = it)) }
                NumberField(stringResource(R.string.field_rounds), fields.rounds, Modifier.weight(1f)) { onFieldsChange(fields.copy(rounds = it)) }
            }
            NumberField(
                stringResource(R.string.field_rest_between_rounds_sec),
                fields.restBetweenRoundsSeconds,
                Modifier.fillMaxWidth(),
                onHelpClick = { showRestGuidance = true },
                helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
            ) {
                onFieldsChange(fields.copy(restBetweenRoundsSeconds = it))
            }
        }
        is StyleFormFields.FollowAlongFields -> {
            NumberField(
                stringResource(R.string.field_default_rest_sec),
                fields.defaultRestSeconds,
                Modifier.fillMaxWidth(),
                onHelpClick = { showRestGuidance = true },
                helpContentDescription = stringResource(R.string.how_much_rest_do_i_need),
            ) {
                onFieldsChange(fields.copy(defaultRestSeconds = it))
            }
        }
    }

    if (usesCircuitExercises) {
        Text(stringResource(R.string.exercises), style = MaterialTheme.typography.titleLarge)
        circuitExercises.forEachIndexed { index, circuitExercise ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = circuitExercise.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.exercise_number, index + 1)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                )
                IconButton(onClick = { circuitPickerIndex = index }) {
                    Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = stringResource(R.string.pick_exercise_number, index + 1))
                }
                IconButton(onClick = { onRemoveCircuitExercise(index) }, enabled = circuitExercises.size > 1) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.remove_exercise_number, index + 1))
                }
            }
        }
        TextButton(onClick = onAddCircuitExercise) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(stringResource(R.string.add_exercise))
        }
    }

    if (usesFollowAlongSteps) {
        Text(stringResource(R.string.sequence), style = MaterialTheme.typography.titleLarge)
        followAlongSteps.forEachIndexed { index, step ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (step.isRest) {
                    OutlinedTextField(
                        value = stringResource(R.string.rest),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.step_number, index + 1)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                } else {
                    OutlinedTextField(
                        value = step.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.step_number, index + 1)) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                    )
                    IconButton(onClick = { followAlongPickerIndex = index }) {
                        Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = stringResource(R.string.pick_exercise_for_step, index + 1))
                    }
                }
                OutlinedTextField(
                    value = step.seconds,
                    onValueChange = { onUpdateFollowAlongSeconds(index, it) },
                    label = { Text(stringResource(if (step.isRest) R.string.field_rest_sec else R.string.field_work_sec)) },
                    keyboardOptions = numberOptions,
                    modifier = Modifier.width(110.dp),
                    singleLine = true,
                )
                IconButton(onClick = { onRemoveFollowAlongStep(index) }, enabled = followAlongSteps.size > 1) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.remove_step_number, index + 1))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onAddFollowAlongExercise) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.add_exercise))
            }
            TextButton(onClick = onAddFollowAlongRest) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Text(stringResource(R.string.add_rest))
            }
        }
    }

    if (showExercisePicker) {
        ExercisePickerDialog(
            onSelected = { exercise ->
                onFieldsChange(fields.withPickedExercise(exercise.name, exercise.id))
                showExercisePicker = false
            },
            onDismiss = { showExercisePicker = false },
        )
    }

    val pickerIndex = circuitPickerIndex
    if (pickerIndex != null) {
        ExercisePickerDialog(
            onSelected = { exercise ->
                onPickCircuitExercise(pickerIndex, exercise.name, exercise.id)
                circuitPickerIndex = null
            },
            onDismiss = { circuitPickerIndex = null },
        )
    }

    val followAlongIndex = followAlongPickerIndex
    if (followAlongIndex != null) {
        ExercisePickerDialog(
            onSelected = { exercise ->
                onPickFollowAlongExercise(followAlongIndex, exercise.name, exercise.id)
                followAlongPickerIndex = null
            },
            onDismiss = { followAlongPickerIndex = null },
        )
    }

    if (showSetsRepsGuidance) {
        SetsRepsGuidanceDialog(onDismiss = { showSetsRepsGuidance = false })
    }

    if (showRestGuidance) {
        RestGuidanceDialog(onDismiss = { showRestGuidance = false })
    }
}

@Composable
private fun ExerciseNameField(
    name: String,
    onPickClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.exercise)) },
            modifier = Modifier.weight(1f),
            singleLine = true,
        )
        IconButton(onClick = onPickClick) {
            Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = stringResource(R.string.pick_from_exercise_library))
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onHelpClick: (() -> Unit)? = null,
    helpContentDescription: String = stringResource(R.string.help),
    onValueChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
        singleLine = true,
        trailingIcon = onHelpClick?.let {
            {
                IconButton(onClick = it) {
                    Icon(Icons.Filled.Info, contentDescription = helpContentDescription)
                }
            }
        },
    )
}
