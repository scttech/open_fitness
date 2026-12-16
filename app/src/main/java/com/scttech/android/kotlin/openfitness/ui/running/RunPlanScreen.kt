package com.scttech.android.kotlin.openfitness.ui.running

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.domain.running.PlanResult
import com.scttech.android.kotlin.openfitness.domain.running.RaceDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.RunWalk
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.domain.running.RunningPlanGenerator
import com.scttech.android.kotlin.openfitness.domain.running.TrainingPaces
import com.scttech.android.kotlin.openfitness.domain.running.isEditable
import com.scttech.android.kotlin.openfitness.ui.calendar.MoveDatePickerDialog
import com.scttech.android.kotlin.openfitness.ui.common.ConfirmDialog
import com.scttech.android.kotlin.openfitness.ui.common.FullScreenLoading
import com.scttech.android.kotlin.openfitness.ui.common.displayName
import com.scttech.android.kotlin.openfitness.ui.common.formatted
import com.scttech.android.kotlin.openfitness.ui.common.formattedWeekdayMonthDay
import java.time.format.TextStyle
import kotlinx.datetime.Clock
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import com.scttech.android.kotlin.openfitness.domain.running.actualWeeklyMiles
import com.scttech.android.kotlin.openfitness.domain.running.matchRuns
import com.scttech.android.kotlin.openfitness.domain.running.weekMonday
import com.scttech.android.kotlin.openfitness.domain.running.isRun
import kotlin.math.roundToInt
import com.scttech.android.kotlin.openfitness.domain.running.RunComparison
import com.scttech.android.kotlin.openfitness.domain.running.Verdict
import com.scttech.android.kotlin.openfitness.domain.running.compareRuns
import com.scttech.android.kotlin.openfitness.domain.running.LapKind
import com.scttech.android.kotlin.openfitness.domain.running.LapResult
import com.scttech.android.kotlin.openfitness.domain.running.RunLap

@Composable
internal fun RunPlanRoute(
    onBackClick: () -> Unit,
    onStatsClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RunPlanViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val setup = uiState as? RunPlanUiState.Setup
    val editedRun by viewModel.editedRun.collectAsStateWithLifecycle()
    val plan = uiState as? RunPlanUiState.Plan
    val edit = editedRun
    if (plan != null && edit != null) {
        val names = plan.workouts.associate { it.id to it.name }
        RunEditScreen(
            edit = edit,
            setup = plan.plan.setup,
            paces = plan.paces,
            onType = viewModel::setRunType,
            onDraft = viewModel::setRunDraft,
            onSave = { viewModel.saveRun { workout, easyPace -> resources.calendarText(workout, easyPace, plan.plan.setup, names) } },
            onSwap = { alternative ->
                viewModel.swapRun(alternative.run) { workout, easyPace ->
                    resources.calendarText(workout, easyPace, plan.plan.setup, names)
                }
            },
            onClose = viewModel::closeRun,
            modifier = modifier,
        )
        return
    }
    // Backing out of "change answers" returns to the saved plan, not out of the screen.
    BackHandler(enabled = setup?.replacing == true, onBack = viewModel::cancelEditing)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.running_plan)) },
                navigationIcon = {
                    IconButton(onClick = if (setup?.replacing == true) viewModel::cancelEditing else onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    // Only a saved plan has runs to send.
                    IconButton(onClick = onStatsClick) {
                        Icon(Icons.Filled.BarChart, contentDescription = stringResource(R.string.run_stats))
                    }
                    if (uiState is RunPlanUiState.Plan) WatchSendAction()
                },
            )
        },
    ) { padding ->
        when (val state = uiState) {
            RunPlanUiState.Loading -> FullScreenLoading(Modifier.padding(padding))
            is RunPlanUiState.Setup -> SetupContent(
                state = state,
                onFormChange = viewModel::updateForm,
                onImport = onStatsClick,
                onSave = {
                    val names = state.workouts.associate { it.id to it.name }
                    viewModel.save { workout, easyPace -> resources.calendarText(workout, easyPace, state.form.toSetup(), names) }
                },
                modifier = Modifier.padding(padding),
            )
            is RunPlanUiState.Plan -> PlanContent(
                state = state,
                onEdit = { viewModel.editAnswers(state.plan) },
                onDelete = viewModel::deletePlan,
                onRunClick = viewModel::openRun,
                onTimeTrial = { seconds ->
                    val names = state.workouts.associate { it.id to it.name }
                    viewModel.recordTimeTrial(seconds) { workout, easyPace ->
                        resources.calendarText(workout, easyPace, state.plan.setup, names)
                    }
                },
                suggestionCard = {
                    state.advice?.let { advice ->
                        PaceSuggestionCard(
                            advice = advice,
                            setup = state.plan.setup,
                            onUpdate = {
                                val names = state.workouts.associate { it.id to it.name }
                                viewModel.updateFitness(advice.fitness) { workout, easyPace ->
                                    resources.calendarText(workout, easyPace, state.plan.setup, names)
                                }
                            },
                            onKeep = viewModel::keepPaces,
                        )
                    }
                },
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun SetupContent(
    state: RunPlanUiState.Setup,
    onFormChange: (RunSetupForm) -> Unit,
    onSave: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        historyItem(state, onFormChange, onImport)
        goalItems(form, onFormChange)
        dayItems(form, onFormChange)
        fitnessItems(form, onFormChange)
        extraItems(form, state.workouts, onFormChange)
        previewItems(state, onSave)
    }
}

private fun LazyListScope.historyItem(state: RunPlanUiState.Setup, onFormChange: (RunSetupForm) -> Unit, onImport: () -> Unit) {
    val form = state.form
    item {
        val history = state.history
        if (history != null) {
            OutlinedButton(onClick = { onFormChange(form.filledFrom(history)) }) {
                Text(stringResource(R.string.run_fill_from_history))
            }
            history.effort?.let { Text(effortSource(it), style = MaterialTheme.typography.bodySmall) }
        } else {
            TextButton(onClick = onImport) { Text(stringResource(R.string.run_import_link)) }
        }
    }
    item { Text(stringResource(R.string.run_setup_intro), style = MaterialTheme.typography.bodyLarge) }
}

/** What is being trained for, when, and from what mileage. */
private fun LazyListScope.goalItems(form: RunSetupForm, onFormChange: (RunSetupForm) -> Unit) {
    item {
        Question(R.string.run_goal_distance) {
            RaceDistance.entries.forEach { distance ->
                Choice(distance == form.goalDistance, stringResource(distance.labelRes)) {
                    onFormChange(form.withGoalDistance(distance))
                }
            }
        }
    }
    item {
        Question(R.string.run_finish_question) {
            Choice(form.hasRaceDate, stringResource(R.string.run_finish_race)) { onFormChange(form.copy(hasRaceDate = true)) }
            Choice(!form.hasRaceDate, stringResource(R.string.run_finish_training)) {
                onFormChange(form.copy(hasRaceDate = false))
            }
        }
    }
    item {
        DateField(R.string.run_start_date, form.startDate) { onFormChange(form.copy(startDate = it)) }
    }
    item {
        if (form.hasRaceDate) {
            DateField(R.string.run_race_date, form.raceDate) { onFormChange(form.copy(raceDate = it)) }
        } else {
            PlanLengthField(form) { onFormChange(form.copy(planWeeks = it)) }
        }
    }
    item {
        NumberField(R.string.run_weekly_miles, form.weeklyMiles) { onFormChange(form.copy(weeklyMiles = it)) }
    }
    item {
        NumberField(R.string.run_longest_miles, form.longestRunMiles) { onFormChange(form.copy(longestRunMiles = it)) }
    }
}

private fun LazyListScope.dayItems(form: RunSetupForm, onFormChange: (RunSetupForm) -> Unit) {
    item {
        Question(R.string.run_available_days) {
            DayOfWeek.entries.forEach { day ->
                Choice(day.ordinal in form.availableDays, day.displayName(TextStyle.SHORT)) {
                    onFormChange(form.toggleDay(day.ordinal))
                }
            }
        }
    }
    if (form.availableDays.size < RunSetupForm.MIN_RUNS) {
        item {
            Text(
                pluralStringResource(R.plurals.run_need_days, RunSetupForm.MIN_RUNS, RunSetupForm.MIN_RUNS),
                color = MaterialTheme.colorScheme.error,
            )
        }
    } else {
        item {
            Question(R.string.run_days_per_week) {
                form.runsPerWeekRange.forEach { days ->
                    Choice(days == form.runsPerWeek, days.toString()) { onFormChange(form.copy(daysPerWeek = days)) }
                }
            }
        }
        item {
            Question(R.string.run_long_day) {
                DayOfWeek.entries.filter { it.ordinal in form.availableDays }.forEach { day ->
                    Choice(day.ordinal == form.longRunDay, day.displayName(TextStyle.SHORT)) {
                        onFormChange(form.copy(longRunDay = day.ordinal))
                    }
                }
            }
        }
    }
}

private fun LazyListScope.fitnessItems(form: RunSetupForm, onFormChange: (RunSetupForm) -> Unit) {
    item {
        Question(R.string.run_fitness_question) {
            Choice(form.useRaceTime, stringResource(R.string.run_fitness_race)) { onFormChange(form.copy(useRaceTime = true)) }
            Choice(!form.useRaceTime, stringResource(R.string.run_fitness_easy)) { onFormChange(form.copy(useRaceTime = false)) }
        }
    }
    if (form.useRaceTime) {
        item {
            Question(R.string.run_race_distance) {
                RaceDistance.entries.forEach { distance ->
                    Choice(distance == form.raceDistance, stringResource(distance.labelRes)) {
                        onFormChange(form.withRaceDistance(distance))
                    }
                }
            }
        }
        item {
            RaceTimeField(
                label = R.string.run_race_time,
                distance = form.raceDistance,
                seconds = form.raceSeconds,
                suggestion = typicalSeconds(form.raceDistance),
                onChange = { onFormChange(form.copy(raceSeconds = it)) },
            )
        }
    } else {
        item {
            PaceField(
                R.string.run_easy_pace,
                form.easyPaceSeconds,
                onChange = { onFormChange(form.copy(easyPaceSeconds = it)) },
            )
        }
    }
    item {
        // Start the picker at what current fitness suggests, once that is known.
        val predicted = form.fitness?.let { TrainingPaces.from(it, null, form.goalDistance).predictedRaceSeconds }
        RaceTimeField(
            label = R.string.run_goal_time,
            distance = form.goalDistance,
            seconds = form.goalSeconds,
            suggestion = predicted ?: typicalSeconds(form.goalDistance),
            onChange = { onFormChange(form.copy(goalSeconds = it)) },
            onClear = { onFormChange(form.copy(goalSeconds = null)) },
        )
    }
}

/** Heart rate, walking, hills and the workouts alongside the running. */
private fun LazyListScope.extraItems(form: RunSetupForm, workouts: List<Workout>, onFormChange: (RunSetupForm) -> Unit) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            NumberField(R.string.run_max_heart_rate, form.maxHeartRate) { onFormChange(form.copy(maxHeartRate = it)) }
            Text(
                stringResource(if (form.maxHeartRateInvalid) R.string.run_max_heart_rate_invalid else R.string.run_max_heart_rate_hint),
                style = MaterialTheme.typography.bodySmall,
                color = if (form.maxHeartRateInvalid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    if (form.parsedMaxHeartRate != null) {
        item {
            Question(R.string.run_easy_target) {
                Choice(!form.heartRateTargets, stringResource(R.string.run_target_by_pace)) {
                    onFormChange(form.copy(heartRateTargets = false))
                }
                Choice(form.heartRateTargets, stringResource(R.string.run_target_by_heart_rate)) {
                    onFormChange(form.copy(heartRateTargets = true))
                }
            }
        }
    }
    item {
        Question(R.string.run_walk_question) {
            Choice(form.runWalk == null, stringResource(R.string.run_none)) { onFormChange(form.copy(runWalk = null)) }
            RunWalk.CHOICES.forEach { ratio ->
                Choice(
                    ratio == form.runWalk,
                    stringResource(
                        R.string.run_walk_choice,
                        RunSetupForm.formatTime(ratio.runSeconds),
                        RunSetupForm.formatTime(ratio.walkSeconds),
                    ),
                ) { onFormChange(form.copy(runWalk = ratio)) }
            }
        }
    }
    item {
        Question(R.string.run_hills_question) {
            Choice(form.includeHills, stringResource(R.string.run_hills_include)) {
                onFormChange(form.copy(includeHills = true))
            }
            Choice(!form.includeHills, stringResource(R.string.run_hills_swap)) {
                onFormChange(form.copy(includeHills = false))
            }
        }
    }
    item { StrengthFields(form, workouts, onFormChange) }
}

private fun LazyListScope.previewItems(state: RunPlanUiState.Setup, onSave: () -> Unit) {
    val form = state.form
    when (val preview = state.preview) {
        null -> item {
            Text(stringResource(R.string.run_setup_incomplete), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        is PlanResult.TooShort -> item {
            Text(
                pluralStringResource(R.plurals.run_too_short, preview.minWeeks, preview.minWeeks),
                color = MaterialTheme.colorScheme.error,
            )
        }
        is PlanResult.Success -> {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        pluralStringResource(R.plurals.run_plan_weeks, preview.weeks, preview.weeks),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(stringResource(R.string.run_peak_long, formatMiles(preview.peakLongRunMiles)))
                    PaceSummary(preview.paces, form.goalDistance)
                    preview.warnings.forEach {
                        Text(stringResource(it.messageRes), color = MaterialTheme.colorScheme.error)
                    }
                    if (state.replacing) Text(stringResource(R.string.run_replace_note))
                    PlanMileageChart(preview.workouts, preview.paces.easy.middle)
                    Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.run_add_to_calendar))
                    }
                }
            }
            weeks(preview.workouts, preview.paces.easy.middle, form.toSetup(), state.workouts.associate { it.id to it.name })
        }
    }
}

@Composable
private fun PlanContent(
    state: RunPlanUiState.Plan,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTimeTrial: (Int) -> Unit,
    onRunClick: (RunWorkout) -> Unit,
    suggestionCard: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    var trialSeconds by rememberSaveable { mutableStateOf<Int?>(null) }
    val trialDistance = RunningPlanGenerator.timeTrialDistance(state.plan.setup.goalDistance)
    var showingEarlier by rememberSaveable { mutableStateOf(false) }
    // Weeks before a change of paces are no longer saved, so they are worked out from the answers.
    val wholePlan = remember(state.plan) {
        val saved = state.plan.workouts
        val generated = (RunningPlanGenerator.generate(state.plan.setup) as? PlanResult.Success)?.workouts.orEmpty()
        val from = saved.minOfOrNull { it.date }
        generated.filter { from == null || it.date < from } + saved
    }
    val easyPace = state.paces.easy.middle
    val scheduled = remember(wholePlan, state.plan) { state.plan.onCalendarDays(wholePlan) }
    val matches = remember(scheduled, state.activities) { matchRuns(scheduled, state.activities, easyPace) }
    val comparisons = remember(matches) { compareRuns(matches, state.paces.easy) }
    val actual = remember(wholePlan, state.activities, state.today) {
        actualWeeklyMiles(wholePlan, state.activities, state.plan.setup, state.today)
    }
    // A week counts as earlier once all of it is past.
    val earlier = remember(wholePlan, state.today) {
        wholePlan.filter { it.date.weekMonday() < state.today.weekMonday() }.map { it.week }.toSet()
    }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(
                        if (state.plan.setup.hasRaceDate) R.string.run_race_on else R.string.run_ends_on,
                        stringResource(state.plan.setup.goalDistance.labelRes),
                        state.plan.setup.raceDate.formatted(),
                    ),
                    style = MaterialTheme.typography.titleLarge,
                )
                PaceSummary(state.paces, state.plan.setup.goalDistance)
                PlanMileageChart(wholePlan, easyPace, actual = actual)
                PlanComparisonChart(comparisons)
                RaceTimeField(
                    label = R.string.run_time_trial_result,
                    distance = trialDistance,
                    seconds = null,
                    suggestion = typicalSeconds(trialDistance),
                    onChange = { trialSeconds = it },
                )
                Text(
                    stringResource(R.string.run_time_trial_hint, stringResource(trialDistance.labelRes)),
                    style = MaterialTheme.typography.bodySmall,
                )
                // The destructive button sits at the far end, well away from the other.
                FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(onClick = onEdit) { Text(stringResource(R.string.run_change_answers)) }
                    Button(
                        onClick = { confirmingDelete = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError,
                        ),
                    ) { Text(stringResource(R.string.run_delete_plan)) }
                }
            }
        }
        item { suggestionCard() }
        item { Text(stringResource(R.string.run_tap_to_change), style = MaterialTheme.typography.bodySmall) }
        if (earlier.isNotEmpty()) {
            item {
                TextButton(onClick = { showingEarlier = !showingEarlier }) {
                    Text(stringResource(if (showingEarlier) R.string.run_hide_earlier else R.string.run_show_earlier))
                }
            }
        }
        weeks(
            scheduled.filter { showingEarlier || it.week !in earlier },
            easyPace,
            state.plan.setup,
            state.workouts.associate { it.id to it.name },
            onRunClick,
            Progress(
                matches,
                comparisons.associateBy { it.planned },
                actual,
                state.today,
                hasRuns = state.activities.isNotEmpty(),
            ),
        )
    }
    trialSeconds?.let { seconds ->
        ConfirmDialog(
            title = stringResource(R.string.run_update_paces),
            text = stringResource(
                R.string.run_update_paces_message,
                stringResource(trialDistance.labelRes),
                RunSetupForm.formatTime(seconds),
            ),
            confirmLabel = stringResource(R.string.ok),
            onConfirm = { trialSeconds = null; onTimeTrial(seconds) },
            onDismiss = { trialSeconds = null },
        )
    }
    if (confirmingDelete) {
        ConfirmDialog(
            title = stringResource(R.string.run_delete_plan),
            text = stringResource(R.string.run_delete_message),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { confirmingDelete = false; onDelete() },
            onDismiss = { confirmingDelete = false },
        )
    }
}

/** How a saved plan is going: the runs done against those planned. */
private class Progress(
    val matches: Map<RunWorkout, RunActivity>,
    val comparisons: Map<RunWorkout, RunComparison>,
    val weekMiles: Map<Int, Double>,
    val today: LocalDate,
    val hasRuns: Boolean,
)

/** One card for each week of [workouts]. */
private fun LazyListScope.weeks(
    workouts: List<RunWorkout>,
    easyPace: Int,
    setup: RunSetup?,
    names: Map<Long, String>,
    onRunClick: ((RunWorkout) -> Unit)? = null,
    progress: Progress? = null,
) {
    items(workouts.groupBy { it.week }.entries.toList(), key = { it.key }) { (week, runs) ->
        WeekCard(week, runs, easyPace, progress) { run ->
            PlannedRun(run, easyPace, setup, names, onRunClick, progress)
        }
    }
}

/** A week's totals above its runs, soonest first. */
@Composable
private fun WeekCard(
    week: Int,
    runs: List<RunWorkout>,
    easyPace: Int,
    progress: Progress?,
    run: @Composable (RunWorkout) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.run_week, week, formatMiles(runs.sumOf { it.estimatedMiles(easyPace) })),
                style = MaterialTheme.typography.titleMedium,
            )
            progress?.weekMiles?.get(week)?.let {
                Text(stringResource(R.string.run_week_actual, formatMiles(it)), color = MaterialTheme.colorScheme.tertiary)
            }
            runs.sortedBy { it.date }.forEach { run(it) }
        }
    }
}

@Composable
private fun PlannedRun(
    run: RunWorkout,
    easyPace: Int,
    setup: RunSetup?,
    names: Map<Long, String>,
    onRunClick: ((RunWorkout) -> Unit)?,
    progress: Progress?,
) {
    val (title, notes) = LocalResources.current.calendarText(run, easyPace, setup, names)
    // Runs already past, or worked out again for past weeks, are not there to change.
    val past = progress != null && run.date < progress.today
    val click = onRunClick?.takeIf { run.isEditable && run.eventId != 0L && !past }
    Column(
        modifier = if (click == null) Modifier else Modifier.fillMaxWidth().clickable { click(run) },
    ) {
        Text(run.date.formattedWeekdayMonthDay(), style = MaterialTheme.typography.labelLarge)
        Text(title, style = MaterialTheme.typography.titleSmall)
        if (notes.isNotEmpty()) {
            Text(notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (progress != null) RunResult(run, easyPace, progress)
    }
}

/** What was run for a planned run, or that nothing was. */
@Composable
private fun RunResult(run: RunWorkout, easyPace: Int, progress: Progress) {
    val done = progress.matches[run]
    if (done == null) {
        if (run.date < progress.today && progress.hasRuns && run.type.isRun) {
            Text(stringResource(R.string.run_none_synced), style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    Text(
        stringResource(
            R.string.run_done_summary,
            formatMiles(done.miles),
            formatMiles(run.estimatedMiles(easyPace)),
            RunSetupForm.formatTime((done.seconds / done.miles).roundToInt()),
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.tertiary,
    )
    val comparison = progress.comparisons[run]
    comparison?.let { ComparisonNotes(it) }
    LapList(done.laps, comparison?.laps)
}

/** How a run's pace and heart rate sat against the plan's. */
@Composable
private fun ComparisonNotes(comparison: RunComparison) {
    PaceNotes(comparison)
    val range = comparison.plannedHeartRate
    val heartRate = comparison.actual.avgHeartRate
    val verdict = comparison.heartRateVerdict
    if (range != null && heartRate != null && verdict != null) {
        VerdictText(stringResource(R.string.run_heart_rate_against, heartRate, range.low, range.high), verdict)
    }
}

@Composable
private fun PaceNotes(comparison: RunComparison) {
    val pace = comparison.targetPace ?: return
    val verdict = comparison.paceVerdict ?: return
    val fast = RunSetupForm.formatTime(pace.fast)
    val slow = RunSetupForm.formatTime(pace.slow)
    if (comparison.byLaps) {
        VerdictText(
            stringResource(R.string.run_reps_summary, RunSetupForm.formatTime(comparison.actualPace), fast, slow),
            verdict,
        )
        RepsOnPace(comparison.laps.orEmpty())
        return
    }
    val message = when (verdict) {
        Verdict.UNDER -> R.string.run_pace_faster
        Verdict.ON_TARGET -> R.string.run_pace_on
        Verdict.OVER -> R.string.run_pace_slower
    }
    VerdictText(stringResource(message, fast, slow), verdict)
}

@Composable
private fun RepsOnPace(laps: List<LapResult>) {
    val reps = laps.filter { it.rep != null && it.verdict != null }
    if (reps.isEmpty()) return
    val on = reps.count { it.verdict == Verdict.ON_TARGET }
    Text(pluralStringResource(R.plurals.run_reps_on_pace, reps.size, on, reps.size), style = MaterialTheme.typography.bodySmall)
}

/** The watch's laps, named by the plan's steps where they could be lined up. */
@Composable
private fun LapList(laps: List<RunLap>, aligned: List<LapResult>?) {
    if (laps.size < 2) return
    var shown by rememberSaveable { mutableStateOf(false) }
    TextButton(onClick = { shown = !shown }) {
        Text(stringResource(if (shown) R.string.run_hide_laps else R.string.run_show_laps))
    }
    if (!shown) return
    (aligned ?: laps.map { LapResult(it, it.kind) }).forEachIndexed { index, result -> LapRow(result, index) }
}

@Composable
private fun lapName(result: LapResult, index: Int): String = when {
    result.rep != null -> stringResource(R.string.run_lap_rep, result.rep)
    result.kind == LapKind.WARMUP -> stringResource(R.string.run_lap_warm_up)
    result.kind == LapKind.COOLDOWN -> stringResource(R.string.run_lap_cool_down)
    result.kind == LapKind.RECOVERY -> stringResource(R.string.run_lap_recovery)
    result.isWork -> stringResource(R.string.run_lap_run)
    else -> stringResource(R.string.run_lap_number, index + 1)
}

@Composable
private fun LapRow(result: LapResult, index: Int) {
    val name = lapName(result, index)
    val time = RunSetupForm.formatTime(result.lap.seconds)
    val pace = result.lap.pace
    val line = if (pace == null) {
        stringResource(R.string.run_lap_still, name, time)
    } else {
        stringResource(R.string.run_lap_line, name, formatMiles(result.lap.miles), time, RunSetupForm.formatTime(pace))
    }
    val verdict = result.verdict
    val target = result.target
    if (verdict == null || target == null) {
        Text(line, style = MaterialTheme.typography.bodySmall)
        return
    }
    VerdictText(line, verdict)
    Text(
        stringResource(R.string.run_lap_target, RunSetupForm.formatTime(target.fast), RunSetupForm.formatTime(target.slow)),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun VerdictText(text: String, verdict: Verdict) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = if (verdict == Verdict.ON_TARGET) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
    )
}

/** A plan entry's title and details: a run's steps, or the name of the workout scheduled. */
internal fun Resources.calendarText(
    workout: RunWorkout,
    easyPace: Int,
    setup: RunSetup?,
    names: Map<Long, String>,
): Pair<String, String> {
    val workoutId = when (workout.type) {
        RunType.STRENGTH -> setup?.strengthWorkoutId
        RunType.MOBILITY -> setup?.mobilityWorkoutId
        else -> return runTitle(workout, easyPace) to runSteps(workout)
    }
    val kind = getString(workout.type.labelRes)
    val name = names[workoutId] ?: return kind to ""
    return getString(R.string.run_cross_title, kind, name) to ""
}

@Composable
private fun StrengthFields(form: RunSetupForm, workouts: List<Workout>, onFormChange: (RunSetupForm) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (workouts.isEmpty()) {
            Text(stringResource(R.string.run_no_workouts), style = MaterialTheme.typography.bodyMedium)
            return@Column
        }
        Question(R.string.run_strength_workout) {
            Choice(form.strengthWorkoutId == null, stringResource(R.string.run_none)) {
                onFormChange(form.copy(strengthWorkoutId = null))
            }
            workouts.forEach { workout ->
                Choice(workout.id == form.strengthWorkoutId, workout.name) {
                    onFormChange(form.copy(strengthWorkoutId = workout.id))
                }
            }
        }
        if (form.strengthWorkoutId != null) {
            Question(R.string.run_strength_per_week) {
                (1..2).forEach { times ->
                    Choice(times == form.strengthPerWeek, times.toString()) { onFormChange(form.copy(strengthPerWeek = times)) }
                }
            }
        }
        Question(R.string.run_mobility_workout) {
            Choice(form.mobilityWorkoutId == null, stringResource(R.string.run_none)) {
                onFormChange(form.copy(mobilityWorkoutId = null))
            }
            workouts.forEach { workout ->
                Choice(workout.id == form.mobilityWorkoutId, workout.name) {
                    onFormChange(form.copy(mobilityWorkoutId = workout.id))
                }
            }
        }
    }
}

@Composable
private fun PaceSummary(paces: TrainingPaces, distance: RaceDistance) {
    val resources = LocalResources.current
    Column {
        Text(
            stringResource(
                R.string.run_predicted,
                stringResource(distance.labelRes),
                RunSetupForm.formatTime(paces.predictedRaceSeconds),
            ),
        )
        Text(stringResource(R.string.run_pace_easy, resources.paceText(paces.easy)))
        Text(stringResource(R.string.run_pace_race, resources.paceText(paces.race)))
        Text(stringResource(R.string.run_pace_tempo, resources.paceText(paces.tempo)))
        Text(stringResource(R.string.run_pace_interval, resources.paceText(paces.interval)))
    }
}

@Composable
private fun Question(label: Int, choices: @Composable () -> Unit) {
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { choices() }
    }
}

@Composable
private fun Choice(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun DateField(label: Int, date: LocalDate?, onPick: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
        OutlinedButton(onClick = { picking = true }) {
            Text(date?.formatted() ?: stringResource(R.string.run_choose_date))
        }
    }
    if (picking) {
        MoveDatePickerDialog(
            initial = date ?: Clock.System.todayIn(TimeZone.currentSystemDefault()),
            onDismiss = { picking = false },
            onConfirm = { picking = false; onPick(it) },
        )
    }
}

@Composable
private fun NumberField(label: Int, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onChange(text.filter(Char::isDigit).take(3)) },
        label = { Text(stringResource(label)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PlanLengthField(form: RunSetupForm, onChange: (Int) -> Unit) {
    val range = RunningPlanGenerator.weekRange(form.goalDistance)
    Column {
        Text(stringResource(R.string.run_plan_length), style = MaterialTheme.typography.titleSmall)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(form.weeks - 1) }, enabled = form.weeks > range.first) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.run_shorter_plan))
            }
            Text(pluralStringResource(R.plurals.run_weeks, form.weeks, form.weeks), style = MaterialTheme.typography.titleMedium)
            IconButton(onClick = { onChange(form.weeks + 1) }, enabled = form.weeks < range.last) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.run_longer_plan))
            }
        }
        form.endDate?.let { Text(stringResource(R.string.run_finishes_on, it.formatted())) }
    }
}
