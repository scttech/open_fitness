package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlin.math.abs

private const val METERS_PER_MILE = 1609.344

/** The distances a fastest time is kept for. */
enum class RecordDistance(val miles: Double) {
    MILE(1.0),
    FIVE_K(RaceDistance.FIVE_K.miles),
    TEN_K(RaceDistance.TEN_K.miles),
    HALF_MARATHON(RaceDistance.HALF_MARATHON.miles),
    MARATHON(RaceDistance.MARATHON.miles),
}

/** A fastest time: [seconds] for [miles], run on [date]. */
data class RunBest(val seconds: Int, val miles: Double, val date: LocalDate) {
    val secondsPerMile: Double get() = seconds / miles
}

/** A watch rarely measures a course exactly, and tends to read long. */
fun isRunOfDistance(miles: Double, target: Double): Boolean = miles >= target * 0.99 && miles <= target * 1.04

/**
 * The fastest time for each distance that has been run: the best stretch inside a run where the run
 * was synced with its track, otherwise the time of a whole run of that distance.
 */
fun runRecords(activities: List<RunActivity>): Map<RecordDistance, RunBest> = RecordDistance.entries.mapNotNull { distance ->
    activities.mapNotNull { run ->
        val effort = run.efforts[distance]
        when {
            effort != null -> RunBest(effort, distance.miles, run.startedAt.date)
            isRunOfDistance(run.miles, distance.miles) -> RunBest(run.seconds, run.miles, run.startedAt.date)
            else -> null
        }
    }.minByOrNull { it.seconds }?.let { distance to it }
}.toMap()

/**
 * The run already held that is the same one as [run]. A file import and a sync can differ by a few
 * seconds in the start time, which would otherwise count the run twice.
 */
fun sameRun(held: List<RunActivity>, run: RunActivity): RunActivity? = held.firstOrNull {
    it.startedAt.date == run.startedAt.date &&
        abs(it.startedAt.time.toSecondOfDay() - run.startedAt.time.toSecondOfDay()) <= 120 &&
        abs(it.miles - run.miles) * METERS_PER_MILE <= 0.02 * run.miles * METERS_PER_MILE
}
