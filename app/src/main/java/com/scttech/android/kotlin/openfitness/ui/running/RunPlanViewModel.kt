package com.scttech.android.kotlin.openfitness.ui.running

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunPlan
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepository
import com.scttech.android.kotlin.openfitness.data.repository.ScheduledRun
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.domain.running.Fitness
import com.scttech.android.kotlin.openfitness.domain.running.HistorySuggestion
import com.scttech.android.kotlin.openfitness.domain.running.PlanResult
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.draftOf
import com.scttech.android.kotlin.openfitness.domain.running.editedWorkout
import com.scttech.android.kotlin.openfitness.domain.running.RunHistory
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.domain.running.RunningPlanGenerator
import com.scttech.android.kotlin.openfitness.domain.running.TrainingPaces
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds
import com.scttech.android.kotlin.openfitness.domain.running.keepingEdits
import com.scttech.android.kotlin.openfitness.domain.running.paces
import com.scttech.android.kotlin.openfitness.domain.running.PaceAdvice
import com.scttech.android.kotlin.openfitness.domain.running.paceAdvice

sealed interface RunPlanUiState {
    data object Loading : RunPlanUiState

    /** Answering the setup questions. [preview] appears once the answers are complete. */
    data class Setup(
        val form: RunSetupForm,
        val preview: PlanResult?,
        val replacing: Boolean,
        /** The profile's own workouts, for strength and mobility. */
        val workouts: List<Workout>,
        /** Answers drawn from imported runs; null without recent ones. */
        val history: HistorySuggestion?,
    ) : RunPlanUiState

    data class Plan(
        val plan: RunPlan,
        val paces: TrainingPaces,
        val today: LocalDate,
        val workouts: List<Workout>,
        /** The runs actually done, from Garmin. */
        val activities: List<RunActivity>,
        /** A change of paces worth offering; null when there is none. */
        val advice: PaceAdvice?,
    ) : RunPlanUiState
}

/** A planned run being changed. [initial] is the draft as it was opened. */
data class RunEdit(val workout: RunWorkout, val initial: RunDraft, val draft: RunDraft)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RunPlanViewModel @Inject constructor(
    private val runPlanRepository: RunPlanRepository,
    private val profileRepository: ProfileRepository,
    private val workoutRepository: WorkoutRepository,
    private val activityRepository: RunActivityRepository,
) : ViewModel() {

    private val today get() = Clock.System.todayIn(TimeZone.currentSystemDefault())

    /** The answers being edited, or null while showing a saved plan. */
    private val editing = MutableStateFlow<RunSetupForm?>(null)

    val uiState: StateFlow<RunPlanUiState> = combine(
        profileRepository.currentProfileId.filterNotNull().flatMapLatest { runPlanRepository.observePlan(it) },
        profileRepository.currentProfileId.filterNotNull().flatMapLatest { workoutRepository.observeWorkoutsForProfile(it) },
        profileRepository.currentProfileId.filterNotNull().flatMapLatest { activityRepository.observe(it) },
        editing,
    ) { plan, workouts, activities, form ->
        if (plan != null && form == null) {
            val advice = paceAdvice(plan.setup, plan.onCalendarDays(plan.workouts), activities, today)
            RunPlanUiState.Plan(plan, plan.setup.paces(), today, workouts, activities, advice)
        } else {
            val typed = form ?: RunSetupForm.blank(today)
            // A chosen workout may have been deleted since.
            val answers = typed.copy(
                strengthWorkoutId = typed.strengthWorkoutId?.takeIf { id -> workouts.any { it.id == id } },
                mobilityWorkoutId = typed.mobilityWorkoutId?.takeIf { id -> workouts.any { it.id == id } },
            )
            RunPlanUiState.Setup(
                form = answers,
                preview = answers.toSetup()?.let { RunningPlanGenerator.generate(it) },
                replacing = plan != null,
                workouts = workouts,
                history = RunHistory.suggest(activities, today),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), RunPlanUiState.Loading)

    fun updateForm(form: RunSetupForm) {
        editing.value = form
    }

    fun editAnswers(plan: RunPlan) {
        editing.value = RunSetupForm.from(plan.setup)
    }

    fun cancelEditing() {
        editing.value = null
    }

    /** Saves the previewed plan; [describe] supplies each entry's calendar title and notes. */
    fun save(describe: (RunWorkout, Int) -> Pair<String, String>) {
        val state = uiState.value as? RunPlanUiState.Setup ?: return
        val setup = state.form.toSetup() ?: return
        store(setup.copy(fitnessDate = today), from = today, describe)
    }

    /** Recalculates the paces from a time trial. */
    fun recordTimeTrial(seconds: Int, describe: (RunWorkout, Int) -> Pair<String, String>) {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        val distance = RunningPlanGenerator.timeTrialDistance(state.plan.setup.goalDistance)
        updateFitness(Fitness.Race(distance, seconds), describe)
    }

    /**
     * Recalculates the paces for [fitness] and replaces the runs from tomorrow on, so today's entry and
     * its check mark stay.
     */
    fun updateFitness(fitness: Fitness, describe: (RunWorkout, Int) -> Pair<String, String>) {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        val saved = state.plan.setup
        val setup = saved.copy(
            fitness = fitness,
            fitnessDate = today,
            strengthWorkoutId = saved.strengthWorkoutId?.takeIf { id -> state.workouts.any { it.id == id } },
            mobilityWorkoutId = saved.mobilityWorkoutId?.takeIf { id -> state.workouts.any { it.id == id } },
        )
        store(setup, from = today.plus(1, DateTimeUnit.DAY), describe)
    }

    /** Turns down the suggested paces; only a later effort is offered again. */
    fun keepPaces() {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            runPlanRepository.updateSetup(profileId, state.plan.setup.copy(fitnessDate = today))
        }
    }

    private fun store(setup: RunSetup, from: LocalDate, describe: (RunWorkout, Int) -> Pair<String, String>) {
        val result = RunningPlanGenerator.generate(setup) as? PlanResult.Success ?: return
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            val current = runPlanRepository.observePlan(profileId).first()
            val workouts = current?.let { keepingEdits(it.setup, it.workouts, setup, result.workouts) } ?: result.workouts
            val runs = workouts
                .filter { it.date >= from }
                .map {
                    val (title, notes) = describe(it, result.paces.easy.middle)
                    ScheduledRun(it, title, notes)
                }
            runPlanRepository.savePlan(profileId, setup, runs, from)
            editing.value = null
        }
    }

    private val runEdit = MutableStateFlow<RunEdit?>(null)
    val editedRun: StateFlow<RunEdit?> = runEdit.asStateFlow()

    fun openRun(workout: RunWorkout) {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        val draft = draftOf(workout, state.paces.easy.middle)
        runEdit.value = RunEdit(workout, draft, draft)
    }

    /** Another type starts from that type's usual answers; going back to the first restores the run's. */
    fun setRunType(type: RunType) {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        runEdit.update {
            when {
                it == null || it.draft.type == type -> it
                type == it.initial.type -> it.copy(draft = it.initial)
                else -> it.copy(draft = RunDraft.of(type, state.paces))
            }
        }
    }

    fun setRunDraft(draft: RunDraft) {
        runEdit.update { it?.copy(draft = draft) }
    }

    fun closeRun() {
        runEdit.value = null
    }

    fun saveRun(describe: (RunWorkout, Int) -> Pair<String, String>) {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        val edit = runEdit.value ?: return
        val changed = editedWorkout(edit.workout, edit.initial, edit.draft, state.plan.setup, state.paces)
        if (changed == edit.workout) closeRun() else swapRun(changed, describe)
    }

    /** Puts [run] in place of the one being edited and closes the editor. */
    fun swapRun(run: RunWorkout, describe: (RunWorkout, Int) -> Pair<String, String>) {
        val state = uiState.value as? RunPlanUiState.Plan ?: return
        closeRun()
        val (title, notes) = describe(run, state.paces.easy.middle)
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            runPlanRepository.updateRun(profileId, ScheduledRun(run, title, notes))
        }
    }

    fun deletePlan() {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            runPlanRepository.deletePlan(profileId, today)
            editing.value = null
        }
    }
}
