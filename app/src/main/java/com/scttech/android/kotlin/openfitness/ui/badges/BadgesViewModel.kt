package com.scttech.android.kotlin.openfitness.ui.badges

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.BadgeRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.domain.model.Badge
import com.scttech.android.kotlin.openfitness.domain.model.EarnedBadge
import com.scttech.android.kotlin.openfitness.domain.running.RecordDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunBest
import com.scttech.android.kotlin.openfitness.domain.running.runRecords
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

sealed interface BadgesUiState {
    data object Loading : BadgesUiState
    data class Success(
        val earned: List<EarnedBadge>,
        /** The fastest run of each distance run so far. */
        val records: Map<RecordDistance, RunBest> = emptyMap(),
    ) : BadgesUiState {
        val earnedBadges: Set<Badge> get() = earned.map { it.badge }.toSet()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BadgesViewModel @Inject constructor(
    profileRepository: ProfileRepository,
    badgeRepository: BadgeRepository,
    runActivityRepository: RunActivityRepository,
) : ViewModel() {

    val uiState: StateFlow<BadgesUiState> = profileRepository.currentProfileId
        .filterNotNull()
        .flatMapLatest { profileId ->
            combine(badgeRepository.observeBadges(profileId), runActivityRepository.observe(profileId)) { earned, runs ->
                BadgesUiState.Success(earned, runRecords(runs))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = BadgesUiState.Loading,
        )
}
