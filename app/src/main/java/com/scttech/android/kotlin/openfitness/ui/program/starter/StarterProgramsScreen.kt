package com.scttech.android.kotlin.openfitness.ui.program.starter

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.ProgramGoalType
import com.scttech.android.kotlin.openfitness.domain.template.StarterGoalProgram
import com.scttech.android.kotlin.openfitness.domain.template.StarterPlan
import com.scttech.android.kotlin.openfitness.ui.common.amount
import com.scttech.android.kotlin.openfitness.ui.common.currentLocale
import com.scttech.android.kotlin.openfitness.ui.common.displayName
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate

@Composable
internal fun StarterProgramsRoute(
    onBackClick: () -> Unit,
    onProgramAdded: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StarterProgramsViewModel = hiltViewModel(),
) {
    val activePlanNames by viewModel.activePlanNames.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val resources by rememberUpdatedState(LocalResources.current)
    val locale by rememberUpdatedState(currentLocale())
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is StarterProgramsEvent.ProgramAdded -> onProgramAdded(event.programId)
                is StarterProgramsEvent.PlanStarted -> snackbarHostState.showSnackbar(
                    resources.getString(R.string.plan_on_calendar_from, event.planName, formatDate(event.startDate, locale)),
                )
            }
        }
    }

    StarterProgramsScreen(
        goalPrograms = viewModel.goalPrograms,
        plans = viewModel.plans,
        activePlanNames = activePlanNames,
        snackbarHostState = snackbarHostState,
        startDateFor = viewModel::startDate,
        onBackClick = onBackClick,
        onAddGoalProgram = viewModel::addGoalProgram,
        onStartPlan = viewModel::startPlan,
        modifier = modifier,
    )
}

@Composable
internal fun StarterProgramsScreen(
    goalPrograms: List<StarterGoalProgram>,
    plans: List<StarterPlan>,
    activePlanNames: Set<String>,
    snackbarHostState: SnackbarHostState,
    startDateFor: (PlanStart) -> LocalDate,
    onBackClick: () -> Unit,
    onAddGoalProgram: (StarterGoalProgram) -> Unit,
    onStartPlan: (StarterPlan, PlanStart) -> Unit,
    modifier: Modifier = Modifier,
) {
    var previewPlan by remember { mutableStateOf<StarterPlan?>(null) }

    previewPlan?.let { plan ->
        PlanPreviewSheet(
            plan = plan,
            isActive = plan.name in activePlanNames,
            startDateFor = startDateFor,
            onDismiss = { previewPlan = null },
            onStart = { start ->
                previewPlan = null
                onStartPlan(plan, start)
            },
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.starter_programs)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "plans-header") {
                SectionHeader(
                    title = stringResource(R.string.multi_week_plans),
                    description = stringResource(R.string.multi_week_plans_description),
                )
            }
            items(plans, key = { "plan-${it.name}" }) { plan ->
                PlanCard(plan = plan, isActive = plan.name in activePlanNames, onClick = { previewPlan = plan })
            }
            item(key = "goals-header") {
                SectionHeader(
                    title = stringResource(R.string.goal_programs),
                    description = stringResource(R.string.goal_programs_description),
                )
            }
            items(goalPrograms, key = { "goal-${it.name}" }) { preset ->
                GoalProgramCard(preset = preset, onAdd = { onAddGoalProgram(preset) })
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, description: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PlanCard(plan: StarterPlan, isActive: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(stringResource(plan.category.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(plan.name, style = MaterialTheme.typography.titleLarge)
            Text(
                plan.summary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                if (isActive) stringResource(R.string.dot_separated, planLength(plan), stringResource(R.string.on_your_calendar)) else planLength(plan),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun GoalProgramCard(preset: StarterGoalProgram, onAdd: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(preset.name, style = MaterialTheme.typography.titleLarge)
            Text(preset.summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.goal_program_summary, preset.exerciseName, goalLabel(preset)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = onAdd) { Text(stringResource(R.string.add_program)) }
            }
        }
    }
}

@Composable
private fun PlanPreviewSheet(
    plan: StarterPlan,
    isActive: Boolean,
    startDateFor: (PlanStart) -> LocalDate,
    onDismiss: () -> Unit,
    onStart: (PlanStart) -> Unit,
) {
    var start by remember { mutableStateOf(PlanStart.NEXT_MONDAY) }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(plan.category.labelRes), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(plan.name, style = MaterialTheme.typography.headlineSmall)
            Text(plan.summary, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            var week = 1
            plan.phases.forEach { phase ->
                HorizontalDivider()
                val weeks = if (phase.weeks == 1) {
                    stringResource(R.string.week_number, week)
                } else {
                    stringResource(R.string.week_range, week, week + phase.weeks - 1)
                }
                week += phase.weeks
                Text(stringResource(R.string.phase_title, weeks, phase.name), style = MaterialTheme.typography.titleMedium)
                DayOfWeek.entries.filter { it in phase.days }.forEach { day ->
                    Text(stringResource(R.string.plan_day_row, day.displayName(TextStyle.SHORT), phase.days.getValue(day)), style = MaterialTheme.typography.bodyLarge)
                }
            }

            HorizontalDivider()
            Text(stringResource(R.string.start), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PlanStart.entries.forEach { option ->
                    val label = when (option) {
                        PlanStart.TODAY -> stringResource(R.string.today)
                        PlanStart.NEXT_MONDAY -> stringResource(R.string.start_on_monday, formatDate(startDateFor(option), currentLocale()))
                    }
                    FilterChip(selected = start == option, onClick = { start = option }, label = { Text(label) })
                }
            }
            if (isActive) {
                Text(
                    stringResource(R.string.plan_already_scheduled),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.close)) }
                Button(onClick = { onStart(start) }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.start_plan)) }
            }
        }
    }
}

/** "8 weeks · 3 sessions a week", or "… · 2 to 3 sessions a week" when it varies. */
@Composable
@ReadOnlyComposable
private fun planLength(plan: StarterPlan): String {
    val perWeek = plan.sessionsPerWeek
    val sessions = if (perWeek.first == perWeek.last) {
        pluralStringResource(R.plurals.sessions_a_week, perWeek.first, perWeek.first)
    } else {
        pluralStringResource(R.plurals.sessions_a_week_range, perWeek.last, perWeek.first, perWeek.last)
    }
    return stringResource(
        R.string.dot_separated,
        pluralStringResource(R.plurals.plan_weeks, plan.totalWeeks, plan.totalWeeks),
        sessions,
    )
}

@Composable
@ReadOnlyComposable
private fun goalLabel(preset: StarterGoalProgram): String = when (preset.goalType) {
    ProgramGoalType.DURATION_SECONDS -> {
        val minutes = preset.goalTarget / 60
        val seconds = preset.goalTarget % 60
        if (seconds == 0) {
            stringResource(R.string.duration_minutes, minutes)
        } else {
            stringResource(R.string.duration_minutes_seconds, minutes, seconds)
        }
    }
    else -> preset.goalType.amount(preset.goalTarget)
}

/** "Mar 3" in [locale]. */
private fun formatDate(date: LocalDate, locale: Locale): String =
    date.toJavaLocalDate().format(DateTimeFormatter.ofPattern("MMM d", locale))
