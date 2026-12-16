package com.scttech.android.kotlin.openfitness.ui.exercise.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.scttech.android.kotlin.openfitness.data.record.PersonalRecordTracker
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.domain.record.ExerciseProgress
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecord
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecords
import com.scttech.android.kotlin.openfitness.domain.record.ProgressMetric
import com.scttech.android.kotlin.openfitness.domain.record.ProgressPoint
import com.scttech.android.kotlin.openfitness.domain.model.Exercise
import com.scttech.android.kotlin.openfitness.ui.navigation.ExerciseDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

sealed interface ExerciseDetailUiState {
    data object Loading : ExerciseDetailUiState
    data class Success(
        val exercise: Exercise,
        /** The active profile's bests on this exercise, empty until they log a set of it. */
        val records: List<PersonalRecord> = emptyList(),
        /** Per-day series for the progress chart, only the metrics the history has. */
        val progress: Map<ProgressMetric, List<ProgressPoint>> = emptyMap(),
    ) : ExerciseDetailUiState
    data object NotFound : ExerciseDetailUiState
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    profileRepository: ProfileRepository,
    personalRecordTracker: PersonalRecordTracker,
) : ViewModel() {

    private val route: ExerciseDetailRoute = savedStateHandle.toRoute()

    // Sets are logged by exercise name, so records follow the name: a renamed exercise starts a fresh set of records.
    val uiState: StateFlow<ExerciseDetailUiState> = exerciseRepository.observeExercise(route.exerciseId)
        .flatMapLatest { exercise ->
            if (exercise == null) return@flatMapLatest flowOf(ExerciseDetailUiState.NotFound)
            profileRepository.currentProfileId.flatMapLatest { profileId ->
                if (profileId == null) {
                    flowOf(ExerciseDetailUiState.Success(exercise))
                } else {
                    personalRecordTracker.observeLoggedSets(profileId).map { sets ->
                        ExerciseDetailUiState.Success(
                            exercise = exercise,
                            records = PersonalRecords.recordsFor(exercise.name, sets),
                            progress = ExerciseProgress.seriesFor(exercise.name, sets),
                        )
                    }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = ExerciseDetailUiState.Loading,
        )

    private val _deleted = MutableSharedFlow<Unit>()
    val deleted: SharedFlow<Unit> = _deleted

    fun deleteExercise() {
        val state = uiState.value
        if (state !is ExerciseDetailUiState.Success) return
        viewModelScope.launch {
            exerciseRepository.deleteExercise(state.exercise)
            _deleted.emit(Unit)
        }
    }
}
