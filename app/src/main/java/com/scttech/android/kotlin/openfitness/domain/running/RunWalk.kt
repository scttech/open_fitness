package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.roundToInt

/** A pace for estimating how far a walk break gets, in seconds per mile. */
internal const val WALK_SECONDS_PER_MILE = 17 * 60

/** Run for [runSeconds], walk for [walkSeconds], and repeat. */
@Serializable
data class RunWalk(val runSeconds: Int, val walkSeconds: Int) {

    companion object {
        val CHOICES = listOf(
            RunWalk(5 * 60, 60), RunWalk(3 * 60, 60), RunWalk(2 * 60, 60), RunWalk(60, 60), RunWalk(30, 30),
        )
    }

    /**
     * [workout] with its distance running broken into run and walk intervals covering about the same
     * ground. Speed work and races are left as they are.
     */
    fun apply(workout: RunWorkout): RunWorkout {
        if (workout.type != RunType.EASY && workout.type != RunType.RECOVERY && !workout.type.isLong) return workout
        val blocks = workout.blocks.flatMap { block ->
            if (block.steps.none { it.kind == StepKind.RUN && it.miles != null }) return@flatMap listOf(block)
            // Repeats cannot be nested, so a repeated block is written out before being split up.
            List(block.times) { block.steps }.flatten().map { step -> intervals(step) }
        }
        return workout.copy(blocks = blocks)
    }

    private fun intervals(step: RunStep): RunBlock {
        val miles = step.miles
        val pace = step.pace
        if (step.kind != StepKind.RUN || miles == null || pace == null) return RunBlock(listOf(step))
        val cycleMiles = runSeconds.toDouble() / pace.middle + walkSeconds.toDouble() / WALK_SECONDS_PER_MILE
        return RunBlock(
            steps = listOf(
                RunStep(StepKind.RUN, seconds = runSeconds, pace = pace),
                RunStep(StepKind.RECOVER, seconds = walkSeconds, effort = Effort.WALK),
            ),
            times = max(1, (miles / cycleMiles).roundToInt()),
        )
    }
}
