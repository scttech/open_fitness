package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt

/** A change of paces worth offering: the fitness to work from, and why. */
sealed interface PaceAdvice {
    val fitness: Fitness.Race

    /** A planned time trial has been run. */
    data class TrialRun(val effort: FitnessEvidence) : PaceAdvice {
        override val fitness get() = effort.fitness
    }

    /** The latest hard runs were mostly [faster], or slower, than planned. */
    data class OffTarget(val faster: Boolean, override val fitness: Fitness.Race) : PaceAdvice

    /** An effort outside a trial supports quicker paces. */
    data class QuickerEffort(val effort: FitnessEvidence) : PaceAdvice {
        override val fitness get() = effort.fitness
    }
}

private const val RECENT_HARD_RUNS = 3
private const val OFF_TARGET_RUNS = 2

/** The most that runs off target move the paces at once, in seconds per mile. */
private const val MAX_SHIFT = 15.0

/**
 * What to offer for a plan whose runs, on their calendar days, are [scheduled]. A time trial counts for
 * more than how ordinary hard runs went, and that for more than a good effort elsewhere. Only what was
 * run since the plan's paces were last confirmed is looked at.
 */
fun paceAdvice(setup: RunSetup, scheduled: List<RunWorkout>, activities: List<RunActivity>, today: LocalDate): PaceAdvice? {
    val since = setup.fitnessDate
    val done = matchRuns(scheduled, activities, setup.paces().easy.middle)
        .filterKeys { since == null || it.date > since }
    return trialResult(setup, done)
        ?: offTarget(setup, done)
        ?: quickerPaces(setup, recentFitness(activities, today, after = since))?.let(PaceAdvice::QuickerEffort)
}

/** The latest trial's time, if it would change the paces. */
private fun trialResult(setup: RunSetup, done: Map<RunWorkout, RunActivity>): PaceAdvice? {
    val distance = RunningPlanGenerator.timeTrialDistance(setup.goalDistance)
    val effort = done.filterKeys { it.type == RunType.TIME_TRIAL }
        .maxByOrNull { it.key.date }
        ?.value
        // The fastest stretch of the distance, so the warm-up and cool-down do not count.
        ?.let { run -> run.efforts[RecordDistance.valueOf(distance.name)]?.let { FitnessEvidence(distance, it, run.startedAt.date) } }
        ?: return null
    return PaceAdvice.TrialRun(effort).takeIf { setup.copy(fitness = effort.fitness).paces() != setup.paces() }
}

private fun offTarget(setup: RunSetup, done: Map<RunWorkout, RunActivity>): PaceAdvice? {
    val recent = compareRuns(done, setup.paces().easy)
        .filter { it.planned.type.testsPace && it.paceVerdict != null }
        .takeLast(RECENT_HARD_RUNS)
    val fast = recent.count { it.paceVerdict == Verdict.UNDER }
    val slow = recent.count { it.paceVerdict == Verdict.OVER }
    // One bad day says little, and runs that disagree say nothing.
    val faster = when {
        fast >= OFF_TARGET_RUNS && slow == 0 -> true
        slow >= OFF_TARGET_RUNS && fast == 0 -> false
        else -> return null
    }
    val off = recent.filter { it.paceVerdict != Verdict.ON_TARGET }
    // How far out, as a share of the target pace.
    val share = off.map { run ->
        val target = run.targetPace?.middle ?: return null
        (run.actualPace - target).toDouble().coerceIn(-MAX_SHIFT, MAX_SHIFT) / target
    }.average()
    return PaceAdvice.OffTarget(faster, setup.shiftedFitness(share))
}

/** Hard running whose pace comes from current fitness; race pace comes from the goal instead. */
private val RunType.testsPace: Boolean
    get() = group == RunGroup.SPEED && this != RunType.RACE_PACE && this < RunType.TIME_TRIAL

/** Today's figure as a marathon time, slowed by [share], or quickened when it is negative. */
private fun RunSetup.shiftedFitness(share: Double): Fitness.Race {
    val marathon = TrainingPaces.predictSeconds(paces().predictedRaceSeconds, goalDistance.miles, RaceDistance.MARATHON.miles)
    return Fitness.Race(RaceDistance.MARATHON, (marathon * (1 + share)).roundToInt())
}
