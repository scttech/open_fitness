package com.scttech.android.kotlin.openfitness.ui.bloodpressure

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.BloodPressureRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

sealed interface BloodPressureUiState {
    data object Loading : BloodPressureUiState
    data class Success(val entries: List<BloodPressureEntry>) : BloodPressureUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BloodPressureViewModel @Inject constructor(
    private val bloodPressureRepository: BloodPressureRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    val uiState: StateFlow<BloodPressureUiState> = profileRepository.currentProfileId
        .filterNotNull()
        .flatMapLatest { profileId -> bloodPressureRepository.observeEntriesForProfile(profileId) }
        .map<List<BloodPressureEntry>, BloodPressureUiState> { BloodPressureUiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = BloodPressureUiState.Loading,
        )

    fun addEntry(systolic: Int, diastolic: Int, pulse: Int?) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            bloodPressureRepository.addEntry(
                BloodPressureEntry(
                    profileId = profileId,
                    date = Clock.System.todayIn(TimeZone.currentSystemDefault()),
                    systolic = systolic,
                    diastolic = diastolic,
                    pulse = pulse,
                ),
            )
        }
    }

    fun deleteEntry(entry: BloodPressureEntry) {
        viewModelScope.launch {
            bloodPressureRepository.deleteEntry(entry)
        }
    }
}
