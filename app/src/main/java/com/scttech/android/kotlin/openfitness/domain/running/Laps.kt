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
    val reps = steps.count { it.isWork }
    if (steps.size < 2 || reps == 0) return null

    var rep = 0
    fun result(lap: RunLap, step: RunStep?): LapResult {
        val work = step?.isWork == true
        val kind = when {
            step == null -> lap.kind
            work -> LapKind.ACTIVE
            step.kind == StepKind.WARMUP -> LapKind.WARMUP
            step.kind == StepKind.COOLDOWN -> LapKind.COOLDOWN
            else -> LapKind.RECOVERY
        }
        val number = if (work && reps > 1) ++rep else null
        return LapResult(lap, kind, number, step?.pace.takeIf { work }, work)
    }

    if (real.size == steps.size && steps.zip(real).all { (step, lap) -> step.fits(lap) }) {
        return real.zip(steps) { lap, step -> result(lap, step) }
    }
    val running = real.filter { it.kind == LapKind.ACTIVE }
    val work = steps.filter { it.isWork }
    val labelled = running.size < real.size
    if (!labelled || running.size != work.size || !work.zip(running).all { (step, lap) -> step.fits(lap) }) return null
    var next = 0
    return real.map { lap -> result(lap, if (lap.kind == LapKind.ACTIVE) work[next++] else null) }
}
