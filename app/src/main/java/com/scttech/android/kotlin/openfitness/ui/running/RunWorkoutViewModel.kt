package com.scttech.android.kotlin.openfitness.ui.running

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplate
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplateRepository
import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import com.scttech.android.kotlin.openfitness.domain.running.RunHistory
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.TrainingPaces
import com.scttech.android.kotlin.openfitness.ui.navigation.RunWorkoutRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn

data class RunWorkoutUiState(
    val name: String,
    val draft: RunDraft,
    /** The running plan's paces, to start new workouts from; null without a plan. */
    val paces: TrainingPaces?,
    val editing: Boolean,
    val onWatch: Boolean,
    /** From the plan or the run history, to start heart rate targets from. */
    val maxHeartRate: Int?,
)

@HiltViewModel
class RunWorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val templateRepository: RunTemplateRepository,
    private val profileRepository: ProfileRepository,
    private val runPlanRepository: RunPlanRepository,
    private val activityRepository: RunActivityRepository,
) : ViewModel() {

    private val templateId = savedStateHandle.toRoute<RunWorkoutRoute>().templateId

    private val state = MutableStateFlow<RunWorkoutUiState?>(null)

    /** Null while loading. */
    val uiState: StateFlow<RunWorkoutUiState?> = state.asStateFlow()

    init {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            val plan = runPlanRepository.observePlan(profileId).first()?.setup
            val paces = plan?.let {
                TrainingPaces.from(it.fitness, it.goalSeconds, it.goalDistance)
            }
            val saved = templateRepository.get(templateId)
            state.value = RunWorkoutUiState(
                name = saved?.name.orEmpty(),
                draft = saved?.draft ?: RunDraft.of(RunType.EASY, paces),
                paces = paces,
                maxHeartRate = plan?.maxHeartRate ?: RunHistory.maxHeartRate(
                    activityRepository.observe(profileId).first(),
                    Clock.System.todayIn(TimeZone.currentSystemDefault()),
                ),
                editing = saved != null,
                onWatch = saved?.onWatch == true,
            )
        }
    }

    fun setName(name: String) = state.update { it?.copy(name = name) }

    fun setType(type: RunType) = state.update {
        if (it == null || it.draft.type == type) it else it.copy(draft = RunDraft.of(type, it.paces))
    }

    fun setDraft(draft: RunDraft) = state.update { it?.copy(draft = draft) }

    fun save(onSaved: () -> Unit) {
        val current = state.value ?: return
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            val id = if (current.editing) templateId else 0L
            templateRepository.save(RunTemplate(id, profileId, current.name.trim(), current.draft, current.onWatch))
            onSaved()
        }
    }
}
