package com.scttech.android.kotlin.openfitness.ui.history

import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.PerformedSet
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.domain.model.SessionResult
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.ui.common.EmptyState
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun HistoryRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(uiState = uiState, modifier = modifier, onBackClick = onBackClick)
}

@Composable
internal fun HistoryScreen(
    uiState: HistoryUiState,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.history)) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                }
            },
            ) },
    ) { padding ->
        when (uiState) {
            HistoryUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is HistoryUiState.Success -> {
                if (uiState.sessions.isEmpty()) {
                    EmptyState(stringResource(R.string.no_sessions_logged), Modifier.padding(padding))
                } else {
                    LazyColumn(
                        modifier = Modifier.padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(uiState.sessions, key = { it.id }) { session ->
                            SessionCard(session)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCard(session: WorkoutSession, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(session.style.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(session.workoutName, style = MaterialTheme.typography.titleLarge)
            val localDateTime = session.startedAt.toLocalDateTime(TimeZone.currentSystemDefault())
            Text(
                "${localDateTime.date}  ${localDateTime.hour.toString().padStart(2, '0')}:${localDateTime.minute.toString().padStart(2, '0')}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            session.result?.let { result ->
                Text(resultSummary(result, LocalWeightUnit.current), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
@ReadOnlyComposable
private fun resultSummary(result: SessionResult, unit: WeightUnit): String = when (result) {
    is SessionResult.TabataResult -> stringResource(
        R.string.dot_separated,
        pluralStringResource(R.plurals.rounds_count, result.roundsCompleted, result.roundsCompleted),
        pluralStringResource(R.plurals.cycles_count, result.cyclesCompleted, result.cyclesCompleted),
    )
    is SessionResult.GreaseTheGrooveResult -> setsAndTotalReps(result.setsLogged)
    is SessionResult.PyramidResult -> setsAndTotalReps(result.setsLogged)
    is SessionResult.DensityResult -> stringResource(
        R.string.rounds_in_time,
        pluralStringResource(R.plurals.rounds_count, result.roundsCompleted, result.roundsCompleted),
        result.elapsedSeconds / 60,
        result.elapsedSeconds % 60,
    )
    is SessionResult.StepLoadingResult -> stringResource(
        R.string.sets_and_top_set,
        pluralStringResource(R.plurals.sets_count, result.setsLogged.size, result.setsLogged.size),
        unit.format(result.setsLogged.maxOfOrNull { it.weightKg ?: 0.0 } ?: 0.0),
    )
    is SessionResult.EmomResult ->
        pluralStringResource(R.plurals.rounds_completed, result.roundsCompleted, result.roundsCompleted)
    is SessionResult.FollowAlongResult ->
        pluralStringResource(R.plurals.exercises_completed, result.exercisesCompleted, result.exercisesCompleted)
}

/** "3 sets · 45 total reps". */
@Composable
@ReadOnlyComposable
private fun setsAndTotalReps(sets: List<PerformedSet>): String {
    val totalReps = sets.sumOf { it.reps ?: 0 }
    return stringResource(
        R.string.dot_separated,
        pluralStringResource(R.plurals.sets_count, sets.size, sets.size),
        pluralStringResource(R.plurals.total_reps_count, totalReps, totalReps),
    )
}
