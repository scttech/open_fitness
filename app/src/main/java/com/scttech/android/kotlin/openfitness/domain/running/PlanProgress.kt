package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** A shorter outing than this share of the planned distance does not tick the run off. */
private const val DONE_SHARE = 0.5

val RunType.isRun: Boolean get() = this != RunType.STRENGTH && this != RunType.MOBILITY

fun LocalDate.weekMonday(): LocalDate = minus(dayOfWeek.ordinal, DateTimeUnit.DAY)

/**
 * The run actually done for each planned run of the same day. Each counts once, the longest going
 * to the longest planned run, so a short warm-up jog does not stand in for the day's workout.
 */
fun matchRuns(workouts: List<RunWorkout>, activities: List<RunActivity>, easyPace: Int): Map<RunWorkout, RunActivity> {
    val done = activities.groupBy { it.startedAt.date }
    return workouts.filter { it.type.isRun }.groupBy { it.date }.flatMap { (date, planned) ->
        planned.sortedByDescending { it.estimatedMiles(easyPace) }
            .zip(done[date].orEmpty().sortedByDescending { it.miles })
    }.toMap()
}

/** Whether [run] went far enough to count as doing this planned run. */
fun RunWorkout.isDoneBy(run: RunActivity, easyPace: Int): Boolean = run.miles >= DONE_SHARE * estimatedMiles(easyPace)

/**
 * The miles really run in each week of the plan that has started, by week number. Empty when no run
 * falls within the plan, as there is then nothing to compare with.
 */
fun actualWeeklyMiles(
    workouts: List<RunWorkout>,
    activities: List<RunActivity>,
    setup: RunSetup,
    today: LocalDate,
): Map<Int, Double> {
    val within = activities.filter { it.startedAt.date >= setup.startDate && it.startedAt.date <= setup.raceDate }
    if (within.isEmpty()) return emptyMap()
    return workouts.associate { it.week to it.date.weekMonday() }
        .filterValues { it <= today }
        .mapValues { (_, monday) ->
            val next = monday.plus(7, DateTimeUnit.DAY)
            within.filter { it.startedAt.date >= monday && it.startedAt.date < next }.sumOf { it.miles }
        }
}
