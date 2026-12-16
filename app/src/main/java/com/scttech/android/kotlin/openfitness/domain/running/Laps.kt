package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.roundToInt

private const val METERS_PER_MILE = 1609.344

/** How far a lap may differ from the step it is taken for. */
private const val STEP_SLACK = 0.25

/** What the watch was doing in a lap; [ACTIVE] covers running with no other label. */
enum class LapKind { WARMUP, ACTIVE, RECOVERY, COOLDOWN }

@Serializable
data class RunLap(val kind: LapKind, val seconds: Int, val meters: Double, val avgHeartRate: Int? = null) {
    val miles: Double get() = meters / METERS_PER_MILE

    /** Seconds per mile; null for a lap standing still. */
    val pace: Int? get() = if (meters > 0) (seconds / miles).roundToInt() else null
}

/** A lap, with the planned step it answers when the two could be lined up. */
data class LapResult(
    val lap: RunLap,
    /** The lap's kind, taken from the plan where it was lined up with a step. */
    val kind: LapKind,
    /** 1 for the first fast part; null for other laps, and when there is only one. */
    val rep: Int? = null,
    val target: PaceRange? = null,
    /** True for the laps the plan's running was done in, as opposed to its warm-up and recoveries. */
    val isWork: Boolean = false,
) {
    val verdict: Verdict? = target?.let { range -> lap.pace?.let { paceVerdict(it, range) } }
}

private val RunStep.isWork: Boolean get() = kind == StepKind.RUN || kind == StepKind.HILL || kind == StepKind.STRIDE

private fun RunStep.fits(lap: RunLap): Boolean {
    val distance = distanceMiles
    val time = seconds
    return when {
        distance != null -> abs(lap.miles - distance) <= STEP_SLACK * distance
        time != null -> abs(lap.seconds - time) <= STEP_SLACK * time
        else -> true
    }
}

/**
 * The laps lined up with the planned steps: one lap per step, as a watch following the workout makes
 * them, or failing that one running lap per running step. Null when neither holds, as with the laps a
 * watch cuts every mile.
 */
fun RunWorkout.alignLaps(laps: List<RunLap>): List<LapResult>? {
    val steps = blocks.flatMap { block -> List(block.times) { block.steps }.flatten() }
    // A stray press at the end of a run leaves a lap of next to nothing.
    val real = laps.filter { it.seconds >= 10 }
    if (steps.size < 2 || steps.none { it.isWork }) return null
    val paired = onePerStep(steps, real) ?: runningLapsOnly(steps, real)
    return paired?.let(::results)
}

private fun allFit(steps: List<RunStep>, laps: List<RunLap>): Boolean =
    steps.size == laps.size && steps.zip(laps).all { (step, lap) -> step.fits(lap) }

private fun onePerStep(steps: List<RunStep>, laps: List<RunLap>): List<Pair<RunLap, RunStep?>>? =
    if (allFit(steps, laps)) laps.zip(steps) else null

/** Matches the running laps alone to the running steps, for a watch that labels its laps. */
private fun runningLapsOnly(steps: List<RunStep>, laps: List<RunLap>): List<Pair<RunLap, RunStep?>>? {
    val running = laps.filter { it.kind == LapKind.ACTIVE }
    val work = steps.filter { it.isWork }
    if (running.size == laps.size || !allFit(work, running)) return null
    val remaining = work.iterator()
    return laps.map { lap -> lap to if (lap.kind == LapKind.ACTIVE) remaining.next() else null }
}

private fun results(paired: List<Pair<RunLap, RunStep?>>): List<LapResult> {
    val reps = paired.count { it.second?.isWork == true }
    var rep = 0
    return paired.map { (lap, step) ->
        val work = step?.isWork == true
        val number = if (work && reps > 1) ++rep else null
        LapResult(lap, kindOf(lap, step), number, step?.pace.takeIf { work }, work)
    }
}

private fun kindOf(lap: RunLap, step: RunStep?): LapKind = when {
    step == null -> lap.kind
    step.isWork -> LapKind.ACTIVE
    step.kind == StepKind.WARMUP -> LapKind.WARMUP
    step.kind == StepKind.COOLDOWN -> LapKind.COOLDOWN
    else -> LapKind.RECOVERY
}
