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
import kotlinx.datetime.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RunPlanRepositoryImpl @Inject constructor(
    private val database: OpenFitnessDatabase,
    private val runPlanDao: RunPlanDao,
    private val scheduleDao: ScheduleDao,
) : RunPlanRepository {

    private val blocks = ListSerializer(RunBlock.serializer())

    override fun observePlan(profileId: Long): Flow<RunPlan?> =
        combine(runPlanDao.observePlan(profileId), runPlanDao.observeWorkouts(profileId)) { plan, workouts ->
            plan?.let {
                RunPlan(
                    setup = entityJson.decodeFromString(RunSetup.serializer(), it.setupJson),
                    workouts = workouts.map { entity -> entity.toDomain() },
                )
            }
        }

    override suspend fun savePlan(profileId: Long, setup: RunSetup, runs: List<ScheduledRun>, today: LocalDate) {
        database.withTransaction {
            removePlan(profileId, today)
            runPlanDao.insertPlan(RunPlanEntity(profileId, entityJson.encodeToString(RunSetup.serializer(), setup)))
            runs.forEach { run ->
                val workout = run.workout
                val event = ScheduledEvent(
                    profileId = profileId,
                    kind = if (workout.type.workoutId(setup) == null) ScheduledEventKind.CUSTOM else ScheduledEventKind.WORKOUT,
                    workoutId = workout.type.workoutId(setup),
                    title = run.title,
                    date = workout.date,
                    notes = run.notes,
                )
                runPlanDao.insertWorkout(
                    RunWorkoutEntity(
                        profileId = profileId,
                        eventId = scheduleDao.insert(event.asEntity()),
                        dateEpochDay = workout.date.toEpochDays().toLong(),
                        week = workout.week,
                        type = workout.type.name,
                        blocksJson = entityJson.encodeToString(blocks, workout.blocks),
                    ),
                )
            }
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
    )
}
