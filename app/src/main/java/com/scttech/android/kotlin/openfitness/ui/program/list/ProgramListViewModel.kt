package com.scttech.android.kotlin.openfitness.ui.program.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepository
import com.scttech.android.kotlin.openfitness.domain.model.Program
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgramListViewModel @Inject constructor(
    private val programRepository: ProgramRepository,
    private val profileRepository: ProfileRepository,
    private val runPlanRepository: RunPlanRepository,
) : ViewModel() {

    val uiState: StateFlow<ProgramListUiState> = profileRepository.currentProfileId
        .filterNotNull()
        .flatMapLatest { profileId ->
            combine(
                programRepository.observeProgramsForProfile(profileId),
                runPlanRepository.observePlan(profileId),
            ) { programs, runPlan ->
                val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
                ProgramListUiState.Success(programs, runPlan, today) as ProgramListUiState
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = ProgramListUiState.Loading,
        )

    fun deleteProgram(program: Program) {
        viewModelScope.launch {
            programRepository.deleteProgram(program)
        }
    }
}
