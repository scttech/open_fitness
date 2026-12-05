package com.scttech.android.kotlin.openfitness.ui.workout.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.ui.common.EmptyState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.labelRes

@Composable
internal fun WorkoutListRoute(
    onWorkoutClick: (Long) -> Unit,
    onNewWorkout: () -> Unit,
    onBrowseTemplates: () -> Unit,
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
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.my_workouts)) },
                actions = {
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
                if (uiState.workouts.isEmpty()) {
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
                    }
                }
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
