package com.scttech.android.kotlin.openfitness.ui.workout.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplate
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplateRepository
import com.scttech.android.kotlin.openfitness.data.repository.ScheduleRepository
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkoutListViewModel @Inject constructor(
    private val workoutRepository: WorkoutRepository,
    private val profileRepository: ProfileRepository,
    private val runTemplateRepository: RunTemplateRepository,
    private val scheduleRepository: ScheduleRepository,
) : ViewModel() {

    val uiState: StateFlow<WorkoutListUiState> = profileRepository.currentProfileId
        .filterNotNull()
        .flatMapLatest { profileId ->
            combine(
                workoutRepository.observeWorkoutsForProfile(profileId),
                runTemplateRepository.observe(profileId),
            ) { workouts, runs -> WorkoutListUiState.Success(workouts, runs) as WorkoutListUiState }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = WorkoutListUiState.Loading,
        )

    /** Puts [run] on the calendar; the entry keeps its text even if the workout changes later. */
    fun scheduleRun(run: RunTemplate, date: LocalDate, title: String, notes: String) {
        viewModelScope.launch {
            scheduleRepository.saveEvent(
                ScheduledEvent(
                    profileId = run.profileId,
                    kind = ScheduledEventKind.CUSTOM,
                    title = title,
                    date = date,
                    notes = notes,
                ),
            )
        }
    }

    fun setOnWatch(run: RunTemplate, onWatch: Boolean) {
        viewModelScope.launch {
            runTemplateRepository.setOnWatch(run.id, onWatch)
        }
    }

    fun deleteRun(run: RunTemplate) {
        viewModelScope.launch {
            runTemplateRepository.delete(run.id)
        }
    }

    fun deleteWorkout(workout: Workout) {
        viewModelScope.launch {
            workoutRepository.deleteWorkout(workout)
        }
    }
}
