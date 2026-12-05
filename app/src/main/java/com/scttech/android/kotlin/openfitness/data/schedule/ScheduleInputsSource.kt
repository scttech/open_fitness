package com.scttech.android.kotlin.openfitness.data.schedule

import com.scttech.android.kotlin.openfitness.data.repository.ProgramRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramSessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.ScheduleRepository
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepository
import com.scttech.android.kotlin.openfitness.domain.model.Program
import com.scttech.android.kotlin.openfitness.domain.model.ProgramDaySkip
import com.scttech.android.kotlin.openfitness.domain.model.ProgramSession
import com.scttech.android.kotlin.openfitness.domain.model.ProgramTest
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleInputs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

/** Everything [com.scttech.android.kotlin.openfitness.domain.schedule.ScheduleProjector] needs for one profile, kept current. */
@Singleton
class ScheduleInputsSource @Inject constructor(
    private val scheduleRepository: ScheduleRepository,
    private val programRepository: ProgramRepository,
    private val programSessionRepository: ProgramSessionRepository,
    private val sessionRepository: SessionRepository,
) {
    fun observe(profileId: Long): Flow<ScheduleInputs> = combine(
        scheduleRepository.observeEvents(profileId),
        programRepository.observeProgramsForProfile(profileId),
        programRepository.observeTestsForProfile(profileId),
        programSessionRepository.observeSessionsForProfile(profileId),
        sessionRepository.observeSessionsForProfile(profileId),
        scheduleRepository.observeProgramDaySkips(profileId),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ScheduleInputs(
            events = values[0] as List<ScheduledEvent>,
            programs = values[1] as List<Program>,
            programTests = values[2] as List<ProgramTest>,
            programSessions = values[3] as List<ProgramSession>,
            workoutSessions = values[4] as List<WorkoutSession>,
            programDaySkips = values[5] as List<ProgramDaySkip>,
        )
    }
}
