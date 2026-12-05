package com.scttech.android.kotlin.openfitness.ui.program.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramGoalType
import com.scttech.android.kotlin.openfitness.domain.model.ProgramTest
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.amount
import com.scttech.android.kotlin.openfitness.ui.common.displayName
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import com.scttech.android.kotlin.openfitness.ui.common.unitRes
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@Composable
internal fun ProgramDetailRoute(
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onRecordTest: (Long) -> Unit,
    onHistoryClick: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProgramDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.deleted.collect { onDeleted() }
    }

    ProgramDetailScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onEditClick = onEditClick,
        onRecordTest = onRecordTest,
        onHistoryClick = onHistoryClick,
        onStartSession = onStartSession,
        onDeleteClick = viewModel::deleteProgram,
        modifier = modifier,
    )
}

@Composable
internal fun ProgramDetailScreen(
    uiState: ProgramDetailUiState,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onRecordTest: (Long) -> Unit,
    onHistoryClick: (Long) -> Unit,
    onStartSession: (Long) -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRestDayWarning by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.program)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (uiState is ProgramDetailUiState.Success) {
                        IconButton(onClick = { onEditClick(uiState.program.id) }) {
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
            ProgramDetailUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            ProgramDetailUiState.NotFound -> FullScreenLoading(Modifier.padding(padding))
            is ProgramDetailUiState.Success -> {
                val program = uiState.program
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(program.name, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(R.string.program_goal_summary, program.goalType.amount(program.goalTarget), program.exerciseName),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    HorizontalDivider()

                    Text(stringResource(R.string.current_prescription), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(program.config.repStrategyConfig.strategy.labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val prescription = program.currentPrescription
                    if (prescription != null) {
                        Text(
                            stringResource(
                                R.string.training_max,
                                program.goalType.amount(prescription.trainingMax),
                                prescription.basedOnTestResult,
                            ),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        prescription.sets.forEach { set ->
                            Text(
                                if (set.isAmrap) {
                                    stringResource(R.string.set_target_amrap, set.setIndex + 1, set.targetValue, stringResource(program.goalType.unitRes))
                                } else {
                                    stringResource(R.string.set_target, set.setIndex + 1, program.goalType.amount(set.targetValue))
                                },
                            )
                        }
                    } else {
                        Text(
                            stringResource(R.string.record_first_test_prompt),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider()

                    Text(stringResource(R.string.testing), style = MaterialTheme.typography.titleLarge)
                    val weeks = program.config.retestEveryWeeks
                    val testDay = program.config.weekSchedule.testDay
                    val retest = if (testDay != null) {
                        pluralStringResource(R.plurals.retest_every_on, weeks, weeks, testDay.displayName())
                    } else {
                        pluralStringResource(R.plurals.retest_every, weeks, weeks)
                    }
                    val nextDue = program.nextTestDueAt?.toLocalDateTime(TimeZone.currentSystemDefault())?.date
                    Text(
                        if (nextDue != null) stringResource(R.string.retest_next_due, retest, nextDue.toString()) else retest,
                        style = MaterialTheme.typography.bodyLarge,
                    )

                    if (uiState.tests.isNotEmpty()) {
                        Text(stringResource(R.string.test_history), style = MaterialTheme.typography.titleMedium)
                        uiState.tests.forEach { test -> TestRow(test, program.goalType) }
                    }

                    Button(
                        onClick = { if (uiState.isRestDayToday) showRestDayWarning = true else onStartSession(program.id) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = prescription != null,
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Text(stringResource(R.string.start_session))
                    }
                    OutlinedButton(onClick = { onRecordTest(program.id) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Timeline, contentDescription = null)
                        Text(stringResource(R.string.record_a_test))
                    }
                    OutlinedButton(onClick = { onHistoryClick(program.id) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.BarChart, contentDescription = null)
                        Text(stringResource(R.string.history))
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.delete_program_title),
            text = stringResource(R.string.delete_program_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                showDeleteConfirm = false
                onDeleteClick()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }

    if (showRestDayWarning && uiState is ProgramDetailUiState.Success) {
        ConfirmDialog(
            title = stringResource(R.string.rest_day_start_title),
            text = stringResource(R.string.rest_day_start_message),
            confirmLabel = stringResource(R.string.start_anyway),
            onConfirm = {
                showRestDayWarning = false
                onStartSession(uiState.program.id)
            },
            onDismiss = { showRestDayWarning = false },
        )
    }
}

@Composable
private fun TestRow(test: ProgramTest, goalType: ProgramGoalType, modifier: Modifier = Modifier) {
    val localDate = test.testedAt.toLocalDateTime(TimeZone.currentSystemDefault()).date
    Text(stringResource(R.string.test_result_row, localDate.toString(), goalType.amount(test.result)), modifier = modifier)
}
