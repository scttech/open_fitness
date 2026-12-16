package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

/** Beats per minute. */
@Serializable
data class HeartRange(val low: Int, val high: Int)

/** Heart rate guidance for easy running, worked from the runner's maximum. */
object HeartRate {

    val PLAUSIBLE_MAX = 120..230

    /** Above this share of the maximum, a run was no longer an easy one. */
    private const val EASY_CEILING = 0.75

    fun easy(max: Int) = range(max, 0.65, EASY_CEILING)

    fun recovery(max: Int) = range(max, 0.60, 0.70)

    fun easyCeiling(max: Int): Int = (max * EASY_CEILING).roundToInt()

    private fun range(max: Int, low: Double, high: Double) = HeartRange((max * low).roundToInt(), (max * high).roundToInt())

    /**
     * Adds the range to the easy-paced running of [workout]. With [asTarget] the watch holds the runner
     * to it in place of the pace. Harder segments are left alone: heart rate trails effort too far.
     */
    fun apply(workout: RunWorkout, max: Int, paces: TrainingPaces, asTarget: Boolean): RunWorkout {
        if (workout.type != RunType.EASY && workout.type != RunType.RECOVERY && !workout.type.isLong) return workout
        val range = if (workout.type == RunType.RECOVERY) recovery(max) else easy(max)
        return workout.copy(
            blocks = workout.blocks.map { block ->
                block.copy(
                    steps = block.steps.map { step ->
                        val pace = step.pace
                        val isEasy = step.kind == StepKind.RUN && pace != null && pace != paces.race && pace.middle > paces.easy.fast
                        if (isEasy) step.copy(heartRate = range, heartRateTarget = asTarget) else step
                    },
                )
            },
        )
    }
}
