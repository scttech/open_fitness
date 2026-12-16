package com.scttech.android.kotlin.openfitness.ui.workout.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplate
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.ui.calendar.MoveDatePickerDialog
import com.scttech.android.kotlin.openfitness.ui.common.EmptyState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import com.scttech.android.kotlin.openfitness.ui.running.WatchSendAction
import com.scttech.android.kotlin.openfitness.ui.running.formatMiles
import com.scttech.android.kotlin.openfitness.ui.running.labelRes as runLabelRes
import com.scttech.android.kotlin.openfitness.ui.running.runSteps
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

@Composable
internal fun WorkoutListRoute(
    onWorkoutClick: (Long) -> Unit,
    onNewWorkout: () -> Unit,
    onBrowseTemplates: () -> Unit,
    onRunWorkoutClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutListScreen(
        uiState = uiState,
        onWorkoutClick = onWorkoutClick,
        onNewWorkout = onNewWorkout,
        onBrowseTemplates = onBrowseTemplates,
        onDeleteWorkout = viewModel::deleteWorkout,
        onRunWorkoutClick = onRunWorkoutClick,
        onScheduleRun = viewModel::scheduleRun,
        onDeleteRun = viewModel::deleteRun,
        onWatchChange = viewModel::setOnWatch,
        modifier = modifier,
    )
}

@Composable
internal fun WorkoutListScreen(
    uiState: WorkoutListUiState,
    onWorkoutClick: (Long) -> Unit,
    onNewWorkout: () -> Unit,
    onBrowseTemplates: () -> Unit,
    onDeleteWorkout: (Workout) -> Unit,
    onRunWorkoutClick: (Long) -> Unit,
    onScheduleRun: (RunTemplate, LocalDate, String, String) -> Unit,
    onDeleteRun: (RunTemplate) -> Unit,
    onWatchChange: (RunTemplate, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var scheduling by remember { mutableStateOf<RunTemplate?>(null) }
    val resources = LocalResources.current
    val locale = resources.configuration.locales[0]
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    scheduling?.let { run ->
        MoveDatePickerDialog(
            initial = Clock.System.todayIn(TimeZone.currentSystemDefault()),
            onDismiss = { scheduling = null },
            onConfirm = { date ->
                scheduling = null
                val workout = RunWorkout(date, 0, run.draft.type, run.draft.blocks())
                val name = run.name.ifBlank { resources.getString(run.draft.type.runLabelRes) }
                // Timed efforts have no distance of their own, so assume an easy pace for them.
                val miles = formatMiles(workout.estimatedMiles(TITLE_PACE))
                onScheduleRun(run, date, resources.getString(R.string.run_title, name, miles), resources.runSteps(workout))
                scope.launch { snackbar.showSnackbar(resources.getString(R.string.run_added_to_calendar, date.formatted(locale))) }
            },
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_workouts)) },
                actions = {
                    if (uiState is WorkoutListUiState.Success && uiState.runs.isNotEmpty()) WatchSendAction()
                    IconButton(onClick = onBrowseTemplates) {
                        Icon(Icons.AutoMirrored.Filled.LibraryBooks, contentDescription = stringResource(R.string.browse_templates))
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewWorkout) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_workout))
            }
        },
    ) { padding ->
        when (uiState) {
            WorkoutListUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is WorkoutListUiState.Success -> {
                if (uiState.workouts.isEmpty() && uiState.runs.isEmpty()) {
                    EmptyState(
                        message = stringResource(R.string.no_workouts_hint),
                        modifier = Modifier.padding(padding),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(uiState.workouts, key = { it.id }) { workout ->
                            WorkoutRow(
                                workout = workout,
                                onClick = { onWorkoutClick(workout.id) },
                                onDelete = { onDeleteWorkout(workout) },
                            )
                        }
                        if (uiState.runs.isNotEmpty()) {
                            item {
                                Text(stringResource(R.string.run_workouts_header), style = MaterialTheme.typography.titleMedium)
                            }
                            items(uiState.runs, key = { "run-${it.id}" }) { run ->
                                RunRow(
                                    run = run,
                                    onClick = { onRunWorkoutClick(run.id) },
                                    onSchedule = { scheduling = run },
                                    onDelete = { onDeleteRun(run) },
                                    onWatchChange = { onWatchChange(run, it) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val TITLE_PACE = 10 * 60

@Composable
private fun RunRow(
    run: RunTemplate,
    onClick: () -> Unit,
    onSchedule: () -> Unit,
    onDelete: () -> Unit,
    onWatchChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val type = stringResource(run.draft.type.runLabelRes)
    val name = run.name.ifBlank { type }
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleLarge)
                if (run.name.isNotBlank()) {
                    Text(type, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilterChip(
                    selected = run.onWatch,
                    onClick = { onWatchChange(!run.onWatch) },
                    label = { Text(stringResource(R.string.watch_on_watch)) },
                    leadingIcon = if (run.onWatch) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                )
            }
            IconButton(onClick = onSchedule) {
                Icon(Icons.Filled.Event, contentDescription = stringResource(R.string.run_schedule_item, name))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item, name))
            }
        }
    }
}

@Composable
private fun WorkoutRow(
    workout: Workout,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(workout.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(workout.style.labelRes),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item, workout.name))
            }
        }
    }
}
