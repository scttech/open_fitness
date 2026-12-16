package com.scttech.android.kotlin.openfitness.ui.program.list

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.repository.RunPlan
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.TrainingPaces
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.amount
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.running.labelRes
import com.scttech.android.kotlin.openfitness.ui.running.runTitle
import kotlinx.datetime.LocalDate

@Composable
internal fun ProgramListRoute(
    onProgramClick: (Long) -> Unit,
    onNewProgram: () -> Unit,
    onBrowseStarters: () -> Unit,
    onRunningClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProgramListScreen(
        uiState = uiState,
        onProgramClick = onProgramClick,
        onNewProgram = onNewProgram,
        onBrowseStarters = onBrowseStarters,
        onRunningClick = onRunningClick,
        onDeleteProgram = viewModel::deleteProgram,
        modifier = modifier,
    )
}

@Composable
internal fun ProgramListScreen(
    uiState: ProgramListUiState,
    onProgramClick: (Long) -> Unit,
    onNewProgram: () -> Unit,
    onBrowseStarters: () -> Unit,
    onRunningClick: () -> Unit,
    onDeleteProgram: (Program) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.programs)) },
                actions = {
                    TextButton(onClick = onBrowseStarters) { Text(stringResource(R.string.starters)) }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onNewProgram) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.new_program))
            }
        },
    ) { padding ->
        when (uiState) {
            ProgramListUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is ProgramListUiState.Success -> {
                if (uiState.programs.isEmpty() && uiState.runPlan == null) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            stringResource(R.string.no_programs_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(onClick = onBrowseStarters) { Text(stringResource(R.string.browse_starter_programs)) }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        uiState.runPlan?.let { plan ->
                            item { RunPlanCard(plan, uiState.today, onClick = onRunningClick) }
                        }
                        items(uiState.programs, key = { it.id }) { program ->
                            ProgramRow(
                                program = program,
                                onClick = { onProgramClick(program.id) },
                                onDelete = { onDeleteProgram(program) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The profile's running plan: where it is heading and what comes next. */
@Composable
private fun RunPlanCard(plan: RunPlan, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val setup = plan.setup
    // Strength and mobility entries have their own workouts; the card is about the running.
    val runs = plan.workouts.filter { it.type < RunType.STRENGTH }
    val next = runs.filter { it.date >= today }.minByOrNull { it.date }
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.run_card_title, stringResource(setup.goalDistance.labelRes)),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                stringResource(
                    if (setup.hasRaceDate) R.string.run_card_race_day else R.string.run_card_finishes,
                    setup.raceDate.formatted(),
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (next == null) {
                Text(stringResource(R.string.run_card_done), style = MaterialTheme.typography.bodySmall)
            } else {
                val easyPace = TrainingPaces.from(setup.fitness, setup.goalSeconds, setup.goalDistance).easy.middle
                Text(
                    stringResource(R.string.run_card_next, next.date.formatted(), LocalResources.current.runTitle(next, easyPace)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                val total = runs.maxOf { it.week }
                LinearProgressIndicator(
                    progress = { (next.week - 1).toFloat() / total },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                Text(
                    stringResource(R.string.run_card_week, next.week, total),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ProgramRow(
    program: Program,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(program.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.program_goal_list_summary, program.goalType.amount(program.goalTarget), program.exerciseName),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete_item, program.name))
                }
            }
            val lastResult = program.lastTestResult
            if (lastResult != null) {
                val progress = (lastResult.toFloat() / program.goalTarget).coerceIn(0f, 1f)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                Text(
                    stringResource(R.string.last_test, program.goalType.amount(lastResult)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    stringResource(R.string.no_test_recorded_yet),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

