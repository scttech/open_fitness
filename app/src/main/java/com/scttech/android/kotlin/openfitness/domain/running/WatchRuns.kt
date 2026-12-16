package com.scttech.android.kotlin.openfitness.domain.running

import com.scttech.android.kotlin.openfitness.domain.model.ScheduledEvent
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** How many days of runs, starting today, go to the watch. It can only hold so many workouts. */
const val WATCH_DAYS = 7

/**
 * The runs to put on the watch: those the calendar still has in the next [WATCH_DAYS] days and that
 * are not checked off. [runs] pairs each plan run with the id of its calendar entry, whose date wins
 * so that moved runs are sent on their new day and deleted ones not at all.
 */
fun runsForWatch(runs: List<Pair<Long, RunWorkout>>, events: List<ScheduledEvent>, today: LocalDate): List<RunWorkout> {
    val byId = events.associateBy { it.id }
    val end = today.plus(WATCH_DAYS, DateTimeUnit.DAY)
    return runs.mapNotNull { (eventId, run) ->
        val event = byId[eventId] ?: return@mapNotNull null
        val wanted = run.type < RunType.STRENGTH && event.date >= today && event.date < end &&
            event.date !in event.completedDates && event.date !in event.skippedDates
        run.copy(date = event.date).takeIf { wanted }
    }.sortedBy { it.date }
}
