package com.scttech.android.kotlin.openfitness.data.repository

import androidx.room.withTransaction
import com.scttech.android.kotlin.openfitness.data.local.OpenFitnessDatabase
import com.scttech.android.kotlin.openfitness.data.local.dao.RunPlanDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ScheduleDao
import com.scttech.android.kotlin.openfitness.data.local.entity.RunPlanEntity
import com.scttech.android.kotlin.openfitness.data.local.entity.RunWorkoutEntity
import com.scttech.android.kotlin.openfitness.data.local.entity.asDomainModel
import com.scttech.android.kotlin.openfitness.data.local.entity.asEntity
import com.scttech.android.kotlin.openfitness.data.local.entityJson
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEventKind
import com.scttech.android.kotlin.openfitness.domain.running.RunBlock
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import com.scttech.android.kotlin.openfitness.domain.running.runsForWatch as selectRunsForWatch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton
import com.scttech.android.kotlin.openfitness.data.local.entity.ScheduledEventEntity
import com.scttech.android.kotlin.openfitness.domain.running.isRun

@Singleton
class RunPlanRepositoryImpl @Inject constructor(
    private val database: OpenFitnessDatabase,
    private val runPlanDao: RunPlanDao,
    private val scheduleDao: ScheduleDao,
) : RunPlanRepository {

    private val blocks = ListSerializer(RunBlock.serializer())

    override fun observePlan(profileId: Long): Flow<RunPlan?> =
        combine(
            runPlanDao.observePlan(profileId),
            runPlanDao.observeWorkouts(profileId),
            scheduleDao.observeEventsForProfile(profileId),
        ) { plan, workouts, events ->
            plan?.let {
                val days = events.associate { event -> event.id to event.dateEpochDay }
                RunPlan(
                    setup = entityJson.decodeFromString(RunSetup.serializer(), it.setupJson),
                    workouts = workouts.map { entity -> entity.toDomain() },
                    movedDates = workouts.mapNotNull { entity ->
                        days[entity.eventId]?.takeIf { day -> day != entity.dateEpochDay }
                            ?.let { day -> entity.eventId to LocalDate.fromEpochDays(day.toInt()) }
                    }.toMap(),
                )
            }
        }.distinctUntilChanged()

    override suspend fun markRunDone(profileId: Long, eventId: Long, date: LocalDate, startedAt: LocalDateTime) {
        database.withTransaction {
            val workout = runPlanDao.getWorkouts(profileId).firstOrNull { it.eventId == eventId }
            if (workout == null || workout.loggedRun == startedAt.toString()) return@withTransaction
            val event = scheduleDao.getEvent(eventId)?.asDomainModel() ?: return@withTransaction
            scheduleDao.update(event.copy(completedDates = event.completedDates + date).asEntity())
            runPlanDao.setLoggedRun(workout.id, startedAt.toString())
        }
    }

    override suspend fun updateSetup(profileId: Long, setup: RunSetup) =
        runPlanDao.updateSetup(profileId, entityJson.encodeToString(RunSetup.serializer(), setup))

    override suspend fun savePlan(profileId: Long, setup: RunSetup, runs: List<ScheduledRun>, today: LocalDate) {
        database.withTransaction {
            val previous = previousRuns(profileId, today)
            removePlan(profileId, today)
            runPlanDao.insertPlan(RunPlanEntity(profileId, entityJson.encodeToString(RunSetup.serializer(), setup)))
            runs.forEach { insertRun(profileId, setup, it, previous[slot(it.workout.date.toEpochDays().toLong(), it.workout.type)]) }
        }
    }

    /** A run already in the plan, and its calendar entry if that is still there. */
    private class Previous(val workout: RunWorkoutEntity, val event: ScheduledEvent?)

    private suspend fun previousRuns(profileId: Long, today: LocalDate): Map<Pair<Long, String>, Previous> =
        runPlanDao.getWorkouts(profileId)
            .filter { it.dateEpochDay >= today.toEpochDays() }
            .associate { slot(it.dateEpochDay, it.toDomain().type) to Previous(it, scheduleDao.getEvent(it.eventId)?.asDomainModel()) }

    /** Which run of the plan this is: the day's run, or its strength or mobility session. */
    private fun slot(epochDay: Long, type: RunType) = epochDay to if (type.isRun) "" else type.name

    private suspend fun insertRun(profileId: Long, setup: RunSetup, run: ScheduledRun, previous: Previous?) {
        val workout = run.workout
        val removed = previous != null && previous.event == null
        runPlanDao.insertWorkout(
            RunWorkoutEntity(
                profileId = profileId,
                eventId = if (removed) previous.workout.eventId else scheduleDao.insert(entry(profileId, setup, run, previous?.event)),
                dateEpochDay = workout.date.toEpochDays().toLong(),
                week = workout.week,
                type = workout.type.name,
                blocksJson = entityJson.encodeToString(blocks, workout.blocks),
                loggedRun = previous?.workout?.loggedRun,
            ),
        )
    }

    private fun entry(profileId: Long, setup: RunSetup, run: ScheduledRun, previous: ScheduledEvent?): ScheduledEventEntity {
        val type = run.workout.type
        val base = previous ?: ScheduledEvent(
            profileId = profileId,
            kind = ScheduledEventKind.CUSTOM,
            title = run.title,
            date = run.workout.date,
        )
        return base.copy(
            id = 0L,
            kind = if (type.workoutId(setup) == null) ScheduledEventKind.CUSTOM else ScheduledEventKind.WORKOUT,
            workoutId = type.workoutId(setup),
            title = run.title,
            notes = run.notes,
        ).asEntity()
    }

    override suspend fun updateRun(profileId: Long, run: ScheduledRun) {
        val workout = run.workout
        database.withTransaction {
            runPlanDao.updateWorkout(profileId, workout.eventId, workout.type.name, entityJson.encodeToString(blocks, workout.blocks))
            // The entry may have been taken off the calendar; the plan still keeps the change.
            scheduleDao.getEvent(workout.eventId)?.let { scheduleDao.update(it.copy(title = run.title, notes = run.notes)) }
        }
    }

    override suspend fun runsForWatch(profileId: Long, today: LocalDate): List<RunWorkout> = selectRunsForWatch(
        runs = runPlanDao.getWorkouts(profileId).map { it.eventId to it.toDomain() },
        events = scheduleDao.getEventsForProfile(profileId).map { it.asDomainModel() },
        today = today,
    )

    override suspend fun deletePlan(profileId: Long, today: LocalDate) {
        database.withTransaction { removePlan(profileId, today) }
    }

    private suspend fun removePlan(profileId: Long, today: LocalDate) {
        runPlanDao.getWorkouts(profileId)
            .filter { it.dateEpochDay >= today.toEpochDays() }
            .forEach { scheduleDao.deleteEvent(it.eventId) }
        runPlanDao.deletePlan(profileId)
    }

    private fun RunType.workoutId(setup: RunSetup): Long? = when (this) {
        RunType.STRENGTH -> setup.strengthWorkoutId
        RunType.MOBILITY -> setup.mobilityWorkoutId
        else -> null
    }

    private fun RunWorkoutEntity.toDomain() = RunWorkout(
        date = LocalDate.fromEpochDays(dateEpochDay.toInt()),
        week = week,
        // Plans saved before other distances were supported call race pace "marathon pace".
        type = RunType.valueOf(if (type == "MARATHON_PACE") RunType.RACE_PACE.name else type),
        blocks = entityJson.decodeFromString(blocks, blocksJson),
        eventId = eventId,
    )
}
