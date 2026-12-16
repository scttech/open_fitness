package com.scttech.android.kotlin.openfitness.ui.program.list

import com.scttech.android.kotlin.openfitness.data.repository.RunPlan
import com.scttech.android.kotlin.openfitness.domain.model.Program
import kotlinx.datetime.LocalDate

sealed interface ProgramListUiState {
    data object Loading : ProgramListUiState
    data class Success(
        val programs: List<Program>,
        val runPlan: RunPlan?,
        val today: LocalDate,
    ) : ProgramListUiState
}
