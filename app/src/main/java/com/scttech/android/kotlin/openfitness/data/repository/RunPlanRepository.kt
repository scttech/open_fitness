package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunWorkout
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** [movedDates] holds, by calendar entry, the runs since moved to another day. */
data class RunPlan(val setup: RunSetup, val workouts: List<RunWorkout>, val movedDates: Map<Long, LocalDate> = emptyMap()) {

    /** [runs] on the days the calendar now has them. */
    fun onCalendarDays(runs: List<RunWorkout>): List<RunWorkout> =
        runs.map { run -> movedDates[run.eventId]?.let { run.copy(date = it) } ?: run }
}

/** A run and the text its calendar entry should carry. */
data class ScheduledRun(val workout: RunWorkout, val title: String, val notes: String)

interface RunPlanRepository {

    fun observePlan(profileId: Long): Flow<RunPlan?>

    /** Saves changed answers without touching the runs. */
    suspend fun updateSetup(profileId: Long, setup: RunSetup)

    /**
     * Replaces any existing plan and puts [runs] on the calendar. A run on a day that already had one
     * takes over its calendar entry's day, time, reminder and check mark, and stays off the calendar if
     * the runner had removed it.
     */
    suspend fun savePlan(profileId: Long, setup: RunSetup, runs: List<ScheduledRun>, today: LocalDate)

    /** Saves a changed run of the plan and the text of its calendar entry. */
    suspend fun updateRun(profileId: Long, run: ScheduledRun)

    /**
     * Ticks off a run's calendar entry for the activity started at [startedAt]. Each activity does
     * this once, so a tick the runner removes stays removed.
     */
    suspend fun markRunDone(profileId: Long, eventId: Long, date: LocalDate, startedAt: LocalDateTime)

    /** The plan's runs that belong on the watch now, soonest first. */
    suspend fun runsForWatch(profileId: Long, today: LocalDate): List<RunWorkout>

    /** Removes the plan and its calendar entries from [today] on; earlier entries stay as history. */
    suspend fun deletePlan(profileId: Long, today: LocalDate)
}
