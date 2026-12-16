package com.scttech.android.kotlin.openfitness.ui.program.starter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramRepository
import com.scttech.android.kotlin.openfitness.data.repository.ScheduleRepository
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.domain.template.StarterGoalProgram
import com.scttech.android.kotlin.openfitness.domain.template.StarterPlan
import com.scttech.android.kotlin.openfitness.domain.template.StarterPrograms
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

/** When a starter plan begins: today, or the coming Monday so week one lines up with the calendar week. */
enum class PlanStart { TODAY, NEXT_MONDAY }

sealed interface StarterProgramsEvent {
    data class ProgramAdded(val programId: Long) : StarterProgramsEvent
    data class PlanStarted(val planName: String, val startDate: LocalDate) : StarterProgramsEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StarterProgramsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val programRepository: ProgramRepository,
    private val exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val scheduleRepository: ScheduleRepository,
) : ViewModel() {

    val goalPrograms: List<StarterGoalProgram> = StarterPrograms.goalPrograms
    val plans: List<StarterPlan> = StarterPrograms.plans

    /** Plans already on the current profile's calendar and not yet finished. */
    val activePlanNames: StateFlow<Set<String>> = profileRepository.currentProfileId
        .filterNotNull()
        .flatMapLatest { scheduleRepository.observeEvents(it) }
        .map { events ->
            val today = today()
            plans.map { it.name }.filter { name ->
                events.any { event ->
                    event.notes.startsWith("$name:") && (event.repeatUntil ?: event.date) >= today
                }
            }.toSet()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), emptySet())

    private val _events = MutableSharedFlow<StarterProgramsEvent>()
    val events: SharedFlow<StarterProgramsEvent> = _events

    fun startDate(start: PlanStart): LocalDate {
        val today = today()
        return when (start) {
            PlanStart.TODAY -> today
            PlanStart.NEXT_MONDAY -> {
                val daysUntilMonday = (DayOfWeek.MONDAY.ordinal - today.dayOfWeek.ordinal + 7) % 7
                today.plus(if (daysUntilMonday == 0) 7 else daysUntilMonday, DateTimeUnit.DAY)
            }
        }
    }

    fun addGoalProgram(preset: StarterGoalProgram) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            val exerciseId = exerciseRepository.observeExercises().first()
                .firstOrNull { it.name.equals(preset.exerciseName, ignoreCase = true) }?.id
            val id = programRepository.saveProgram(preset.toProgram(profileId, exerciseId, Clock.System.now()))
            _events.emit(StarterProgramsEvent.ProgramAdded(id))
        }
    }

    /**
     * Copies each of [plan]'s templates into the profile's workouts (reusing a workout of the same
     * name if the profile already has one), then puts the plan on the calendar.
     */
    fun startPlan(plan: StarterPlan, start: PlanStart) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            val owned = workoutRepository.observeWorkoutsForProfile(profileId).first()
            val templates = workoutRepository.observeTemplates().first()
            val workoutIds = plan.templateNames.mapNotNull { name ->
                val existing = owned.firstOrNull { it.name.equals(name, ignoreCase = true) }
                val id = existing?.id
                    ?: templates.firstOrNull { it.name == name }?.let { workoutRepository.copyTemplateToProfile(it, profileId) }
                id?.let { name to it }
            }.toMap()
            val startDate = startDate(start)
            StarterPrograms.planEvents(plan, profileId, startDate, workoutIds)
                .forEach { scheduleRepository.saveEvent(it) }
            _events.emit(StarterProgramsEvent.PlanStarted(plan.name, startDate))
        }
    }

    private fun today(): LocalDate = Clock.System.todayIn(TimeZone.currentSystemDefault())
}
