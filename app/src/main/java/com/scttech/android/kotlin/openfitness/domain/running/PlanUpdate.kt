package com.scttech.android.kotlin.openfitness.domain.running

// Working a plan out again, after a change of paces or answers, without losing what was changed by hand.

/**
 * [fresh], with the runs the runner had edited in [saved] put back in place of those on the same day.
 * A saved run counts as edited when it differs from what [oldSetup] generates. Edited runs take the
 * new paces wherever they still had the plan's old ones; a pace the runner chose stays.
 */
fun keepingEdits(oldSetup: RunSetup, saved: List<RunWorkout>, newSetup: RunSetup, fresh: List<RunWorkout>): List<RunWorkout> {
    val generated = (RunningPlanGenerator.generate(oldSetup) as? PlanResult.Success)?.workouts.orEmpty()
        .filter { it.isEditable }.associateBy { it.date }
    val edited = saved.filter { run ->
        val original = generated[run.date]
        run.isEditable && original != null && (run.type != original.type || run.blocks != original.blocks)
    }.associateBy { it.date }
    if (edited.isEmpty()) return fresh
    val paces = paceChanges(oldSetup.paces(), newSetup.paces())
    return fresh.map { run ->
        val mine = edited[run.date]?.takeIf { run.isEditable }
        if (mine == null) run else run.copy(type = mine.type, blocks = mine.blocks.map { it.withPaces(paces) })
    }
}

fun RunSetup.paces(): TrainingPaces = TrainingPaces.from(fitness, goalSeconds, goalDistance)

private fun RunBlock.withPaces(changes: Map<PaceRange, PaceRange>): RunBlock =
    copy(steps = steps.map { step -> step.copy(pace = step.pace?.let { changes[it] ?: it }) })

/** Every range a plan or the run builder takes from [old], and what [new] has in its place. */
private fun paceChanges(old: TrainingPaces, new: TrainingPaces): Map<PaceRange, PaceRange> {
    fun ranges(paces: TrainingPaces): List<PaceRange> {
        val named = listOf(paces.easy, paces.race, paces.steady, paces.tempo, paces.interval)
        // The builder sets a single pace with a little room either side.
        val single = listOf(
            paces.easy.middle, paces.easy.slow, paces.steady.middle,
            paces.tempo.middle, paces.interval.middle, paces.interval.fast,
        )
        return named + SPREADS.flatMap { spread -> single.map { PaceRange(it - spread, it + spread) } }
    }
    // Where two ranges coincide, the named one, listed first, wins.
    return ranges(old).zip(ranges(new)).asReversed().toMap()
}

private val SPREADS = listOf(5, 20)
