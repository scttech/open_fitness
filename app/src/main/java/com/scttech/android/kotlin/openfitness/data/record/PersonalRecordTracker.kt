package com.scttech.android.kotlin.openfitness.data.record

import com.scttech.android.kotlin.openfitness.data.repository.ProgramRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramSessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepository
import com.scttech.android.kotlin.openfitness.domain.model.PerformedSet
import com.scttech.android.kotlin.openfitness.domain.record.LoggedSet
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecord
import com.scttech.android.kotlin.openfitness.domain.record.PersonalRecords
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import javax.inject.Inject
import javax.inject.Singleton

/** Reads a profile's logged sets out of workout and program history for [PersonalRecords]. */
@Singleton
class PersonalRecordTracker @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val programSessionRepository: ProgramSessionRepository,
    private val programRepository: ProgramRepository,
) {
    fun observeLoggedSets(profileId: Long): Flow<List<LoggedSet>> = combine(
        sessionRepository.observeSessionsForProfile(profileId),
        programSessionRepository.observeSessionsForProfile(profileId),
        programRepository.observeProgramsForProfile(profileId),
        PersonalRecords::setsFrom,
    )

    fun observeRecordsFor(profileId: Long, exerciseName: String): Flow<List<PersonalRecord>> =
        observeLoggedSets(profileId).map { PersonalRecords.recordsFor(exerciseName, it) }

    /** Call before the session is saved, so its own sets are not part of the history it is compared with. */
    suspend fun newRecordsIn(profileId: Long, sets: List<PerformedSet>): List<PersonalRecord> {
        val history = observeLoggedSets(profileId).first()
        return PersonalRecords.newRecords(history, PersonalRecords.loggedSets(sets, Clock.System.now(), sessionKey = "current"))
    }
}
