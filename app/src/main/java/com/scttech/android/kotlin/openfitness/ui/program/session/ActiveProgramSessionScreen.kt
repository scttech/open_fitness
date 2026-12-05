package com.scttech.android.kotlin.openfitness.ui.program.session

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.ui.common.amount
import com.scttech.android.kotlin.openfitness.ui.common.animation.ExerciseAnimationFor
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecord
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.LocalWeightUnit
import com.scttech.android.kotlin.openfitness.ui.common.NewPersonalRecords
import com.scttech.android.kotlin.openfitness.ui.common.KeepScreenOn
import com.scttech.android.kotlin.openfitness.ui.common.asString
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.timer.PhaseTimerDisplay
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerColorPrefs
import com.scttech.android.kotlin.openfitness.ui.common.unitRes

@Composable
internal fun ActiveProgramSessionRoute(
    onBackClick: () -> Unit,
    onFinished: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveProgramSessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val timerColors by viewModel.timerColors.collectAsStateWithLifecycle()

    KeepScreenOn()

    ActiveProgramSessionScreen(
        uiState = uiState,
        timerColors = timerColors,
        onBackClick = onBackClick,
        onValueInputChange = viewModel::updateValueInput,
        onLogSet = viewModel::logSet,
        onFinish = viewModel::finishSession,
        onToggleRestRunning = viewModel::toggleRestRunning,
        onSkipRest = viewModel::skipRest,
        onDone = onFinished,
        onExerciseClick = onExerciseClick,
        modifier = modifier,
    )
}

@Composable
internal fun ActiveProgramSessionScreen(
    uiState: ActiveProgramSessionUiState,
    timerColors: TimerColorPrefs,
    onBackClick: () -> Unit,
    onValueInputChange: (String) -> Unit,
    onLogSet: () -> Unit,
    onFinish: () -> Unit,
    onToggleRestRunning: () -> Unit,
    onSkipRest: () -> Unit,
    onDone: () -> Unit,
    onExerciseClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(if (uiState is ActiveProgramSessionUiState.InProgress) uiState.program.name else stringResource(R.string.session)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        when (uiState) {
            ActiveProgramSessionUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is ActiveProgramSessionUiState.InProgress -> {
                val restTimerState = uiState.restTimerState
                if (uiState.isFinished) {
                    SessionCompleteContent(
                        message = uiState.completionMessage?.asString().orEmpty(),
                        setsLogged = uiState.loggedSets.size,
                        newRecords = uiState.newRecords,
                        onDone = onDone,
                        modifier = Modifier.padding(padding),
                    )
                } else if (restTimerState != null) {
                    Column(
                        modifier = Modifier.padding(padding).fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        PhaseTimerDisplay(
                            state = restTimerState,
                            workColor = timerColors.workColor,
                            restColor = timerColors.restColor,
                            onPauseResume = onToggleRestRunning,
                            onSkip = onSkipRest,
                            skipLabel = stringResource(R.string.skip_rest),
                            comingUpLabel = uiState.program.exerciseName,
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        val exerciseId = uiState.program.exerciseId
                        Text(
                            uiState.program.exerciseName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (exerciseId != null) MaterialTheme.colorScheme.primary else Color.Unspecified,
                            modifier = if (exerciseId != null) Modifier.clickable { onExerciseClick(exerciseId) } else Modifier,
                        )
                        ExerciseAnimationFor(
                            exerciseId = exerciseId,
                            exerciseName = uiState.program.exerciseName,
                            modifier = Modifier.fillMaxWidth().height(180.dp),
                        )
                        val target = uiState.nextSetTarget
                        val totalSets = uiState.totalSets
                        Text(
                            when {
                                target == null -> stringResource(R.string.free_set_no_target)
                                uiState.nextSetIsAmrap ->
                                    stringResource(R.string.target_amrap, target, stringResource(uiState.program.goalType.unitRes))
                                else -> stringResource(R.string.target_amount, uiState.program.goalType.amount(target))
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (totalSets != null) {
                            Text(
                                stringResource(R.string.set_of_total, uiState.loggedSets.size + 1, totalSets),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }

                        OutlinedTextField(
                            value = uiState.valueInput,
                            onValueChange = onValueInputChange,
                            label = {
                                val locale = currentLocale()
                                Text(stringResource(uiState.program.goalType.unitRes).replaceFirstChar { it.titlecase(locale) })
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )

                        Button(onClick = onLogSet, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                if (totalSets != null && uiState.loggedSets.size + 1 >= totalSets) {
                                    stringResource(R.string.log_final_set)
                                } else {
                                    stringResource(R.string.log_set_number, uiState.loggedSets.size + 1)
                                },
                            )
                        }

                        Text(stringResource(R.string.logged_sets), style = MaterialTheme.typography.titleLarge)
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.loggedSets) { set ->
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(stringResource(R.string.set_number, set.setIndex + 1))
                                        Text(uiState.program.goalType.amount(set.reps ?: 0))
                                    }
                                }
                            }
                        }

                        OutlinedButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.finish_session))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionCompleteContent(
    message: String,
    setsLogged: Int,
    newRecords: List<PersonalRecord>,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.session_complete), style = MaterialTheme.typography.headlineSmall)
        Text(
            pluralStringResource(R.plurals.sets_logged, setsLogged, setsLogged),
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
