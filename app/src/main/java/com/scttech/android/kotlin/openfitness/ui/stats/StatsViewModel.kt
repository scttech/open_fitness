package com.scttech.android.kotlin.openfitness.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramSessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepository
import com.scttech.android.kotlin.openfitness.domain.goal.WeeklyProgress
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.ui.common.UiText
import com.scttech.android.kotlin.openfitness.ui.common.labelRes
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
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

private const val WEEK_COUNT = 8

data class WeekBucket(val weekStart: LocalDate, val sessionCount: Int)

sealed interface StatsUiState {
    data object Loading : StatsUiState
    data class Success(
        val profileId: Long,
        val weeklyBuckets: List<WeekBucket>,
        val totalSessions: Int,
        val sessionsByStyle: Map<UiText, Int>,
        val weeklyProgress: WeeklyProgress,
    ) : StatsUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
    sessionRepository: SessionRepository,
    programSessionRepository: ProgramSessionRepository,
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    val uiState: StateFlow<StatsUiState> = profileRepository.observeCurrentProfile()
        .filterNotNull()
        .flatMapLatest { profile ->
            combine(
                sessionRepository.observeSessionsForProfile(profile.id),
                programSessionRepository.observeSessionsForProfile(profile.id),
            ) { sessions, programSessions -> buildStats(profile, sessions, programSessions) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = StatsUiState.Loading,
        )

    /** Sets the active profile's weekly session goal; null turns it off. */
    fun setWeeklyGoal(goal: Int?) {
        val profileId = (uiState.value as? StatsUiState.Success)?.profileId ?: return
        viewModelScope.launch { profileRepository.setWeeklySessionGoal(profileId, goal) }
    }

    private fun buildStats(
        profile: Profile,
        sessions: List<WorkoutSession>,
        programSessions: List<ProgramSession>,
    ): StatsUiState.Success {
        val timeZone = TimeZone.currentSystemDefault()
        val today = Clock.System.todayIn(timeZone)
        val dates = WeeklyProgress.sessionDates(sessions, programSessions, timeZone)
        val thisWeekStart = WeeklyProgress.weekStartOf(today)
        val countsByWeek = dates.groupingBy(WeeklyProgress::weekStartOf).eachCount()
        val buckets = (WEEK_COUNT - 1 downTo 0).map { weeksAgo ->
            val weekStart = thisWeekStart.minus(weeksAgo * 7, DateTimeUnit.DAY)
            WeekBucket(weekStart, countsByWeek[weekStart] ?: 0)
        }

        val completedPrograms = programSessions.count { it.isCompleted }
        val byStyle: Map<UiText, Int> = sessions.filter { it.isCompleted }
            .groupingBy { UiText.Resource(it.style.labelRes) }.eachCount()
        return StatsUiState.Success(
            profileId = profile.id,
            weeklyBuckets = buckets,
            totalSessions = dates.size,
            sessionsByStyle = if (completedPrograms > 0) {
                byStyle + (UiText.Resource(R.string.program_sessions) to completedPrograms)
            } else {
                byStyle
            },
            weeklyProgress = WeeklyProgress.from(dates, profile.weeklySessionGoal, today),
        )
    }
}
