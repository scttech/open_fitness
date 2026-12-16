package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

data class RunPlan(val setup: RunSetup, val workouts: List<RunWorkout>)

/** A run and the text its calendar entry should carry. */
data class ScheduledRun(val workout: RunWorkout, val title: String, val notes: String)

interface RunPlanRepository {

    fun observePlan(profileId: Long): Flow<RunPlan?>

    /** Replaces any existing plan and puts [runs] on the calendar. */
    suspend fun savePlan(profileId: Long, setup: RunSetup, runs: List<ScheduledRun>, today: LocalDate)

    /** The plan's runs that belong on the watch now, soonest first. */
    suspend fun runsForWatch(profileId: Long, today: LocalDate): List<RunWorkout>

    /** Removes the plan and its calendar entries from [today] on; earlier entries stay as history. */
    suspend fun deletePlan(profileId: Long, today: LocalDate)
}
