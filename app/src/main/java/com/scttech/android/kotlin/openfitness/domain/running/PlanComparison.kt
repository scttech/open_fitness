package com.scttech.android.kotlin.openfitness.domain.running

import kotlin.math.roundToInt

/** Seconds per mile outside the planned range that still count as on pace, as a watch is not exact. */
private const val PACE_LEEWAY = 10

/** Past this share of the time spent hard with no set pace, the run's average cannot be predicted. */
private const val MAX_UNPACED_HARD = 0.1

enum class Verdict { UNDER, ON_TARGET, OVER }

/** Which runs are charted together, as their paces are alike. */
enum class RunGroup { EASY, LONG, SPEED }

val RunType.group: RunGroup
    get() = when {
        this == RunType.EASY || this == RunType.RECOVERY -> RunGroup.EASY
        isLong -> RunGroup.LONG
        else -> RunGroup.SPEED
    }

/** A planned run beside what was done. Paces are seconds per mile. */
data class RunComparison(
    val planned: RunWorkout,
    val actual: RunActivity,
    val plannedMiles: Double,
    /** The whole run's expected average; null when the plan does not set it. */
    val plannedPace: PaceRange?,
    val plannedHeartRate: HeartRange?,
    /** The run's laps against the plan's steps; null when they could not be lined up. */
    val laps: List<LapResult>? = null,
) {
    /** The laps with a pace to meet. */
    private val paced = laps.orEmpty().filter { it.target != null && it.lap.pace != null }

    /** True when the paces compared are those of the fast parts alone, without warm-up and recoveries. */
    val byLaps: Boolean = paced.isNotEmpty()

    val targetPace: PaceRange? = if (byLaps) {
        val miles = paced.sumOf { it.lap.miles }
        PaceRange(
            (paced.sumOf { it.lap.miles * (it.target?.fast ?: 0) } / miles).roundToInt(),
            (paced.sumOf { it.lap.miles * (it.target?.slow ?: 0) } / miles).roundToInt(),
        )
    } else {
        plannedPace
    }

    val actualPace: Int = if (byLaps) {
        (paced.sumOf { it.lap.seconds } / paced.sumOf { it.lap.miles }).roundToInt()
    } else {
        (actual.seconds / actual.miles).roundToInt()
    }

    /** [Verdict.UNDER] is a smaller number of seconds per mile: faster than planned. */
    val paceVerdict: Verdict? = targetPace?.let { paceVerdict(actualPace, it) }

    val heartRateVerdict: Verdict? = plannedHeartRate?.let { range ->
        actual.avgHeartRate?.let { verdict(it, range.low, range.high) }
    }

    private fun verdict(value: Int, low: Int, high: Int) = when {
        value < low -> Verdict.UNDER
        value > high -> Verdict.OVER
        else -> Verdict.ON_TARGET
    }
}

/** How [pace] sits against [range], allowing for the watch. */
fun paceVerdict(pace: Int, range: PaceRange): Verdict = when {
    pace < range.fast - PACE_LEEWAY -> Verdict.UNDER
    pace > range.slow + PACE_LEEWAY -> Verdict.OVER
    else -> Verdict.ON_TARGET
}

/**
 * The average pace the whole run should come to, warm-up and recoveries included, as that is what an
 * activity records. Null for runs held to heart rate, and for those mostly run by feel.
 */
fun RunWorkout.plannedAveragePace(easy: PaceRange): PaceRange? {
    val steps = blocks.flatMap { block -> block.steps.map { it to block.times } }
    if (steps.any { it.first.heartRateTarget }) return null

    fun average(paceOf: (PaceRange) -> Int): Int? {
        var miles = 0.0
        var seconds = 0.0
        var unpacedHard = 0.0
        steps.forEach { (step, times) ->
            val pace = step.assumedPace(easy, paceOf)
            val distance = step.distanceMiles ?: ((step.seconds ?: 0).toDouble() / pace)
            miles += times * distance
            seconds += times * distance * pace
            if (step.isUnpacedHard) unpacedHard += times * distance * pace
        }
        return if (miles <= 0 || unpacedHard > MAX_UNPACED_HARD * seconds) null else (seconds / miles).roundToInt()
    }

    val fast = average { it.fast }
    val slow = average { it.slow }
    return if (fast == null || slow == null) null else PaceRange(fast, slow)
}

private fun RunStep.assumedPace(easy: PaceRange, paceOf: (PaceRange) -> Int): Int =
    pace?.let(paceOf) ?: if (effort == Effort.WALK) WALK_SECONDS_PER_MILE else paceOf(easy)

private val RunStep.isUnpacedHard: Boolean get() = pace == null && effort?.let { it > Effort.EASY } == true

/** The heart rate range of the run's main stretch, if it has one. */
fun RunWorkout.plannedHeartRate(easyPace: Int): HeartRange? = blocks
    .flatMap { block -> block.steps.map { it to block.times } }
    .maxByOrNull { (step, times) -> times * (step.distanceMiles ?: ((step.seconds ?: 0).toDouble() / easyPace)) }
    ?.first?.heartRate

/** Each planned run that was done, oldest first. */
fun compareRuns(matches: Map<RunWorkout, RunActivity>, easy: PaceRange): List<RunComparison> = matches
    .filter { (planned, actual) -> planned.isDoneBy(actual, easy.middle) }
    .map { (planned, actual) ->
        RunComparison(
            planned = planned,
            actual = actual,
            plannedMiles = planned.estimatedMiles(easy.middle),
            plannedPace = planned.plannedAveragePace(easy),
            plannedHeartRate = planned.plannedHeartRate(easy.middle),
            laps = planned.alignLaps(actual.laps),
        )
    }
    .sortedBy { it.planned.date }
