package com.scttech.android.kotlin.openfitness.ui.running

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.domain.running.RunHistory
import com.scttech.android.kotlin.openfitness.domain.running.RunningStats
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

/** How the last import went: the number of runs read, or null if the file could not be read. */
data class ImportResult(val runs: Int?)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RunStatsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val activityRepository: RunActivityRepository,
) : ViewModel() {

    /** Null while loading. */
    val stats: StateFlow<RunningStats?> = profileRepository.currentProfileId
        .filterNotNull()
        .flatMapLatest { activityRepository.observe(it) }
        .map { RunHistory.stats(it, Clock.System.todayIn(TimeZone.currentSystemDefault())) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val result = MutableStateFlow<ImportResult?>(null)
    val importResult: StateFlow<ImportResult?> = result.asStateFlow()

    fun import(file: Uri) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            result.value = ImportResult(activityRepository.importGarminCsv(profileId, file))
        }
    }
}
