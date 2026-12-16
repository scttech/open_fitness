package com.scttech.android.kotlin.openfitness.domain.running

import kotlin.math.abs

/** The types that are easy running, and so may be broken up with walking. */
private val PACED_EASY = setOf(RunType.EASY, RunType.RECOVERY) + RunType.entries.filter { it.isLong }

private val RunStep.isMain: Boolean get() = kind != StepKind.WARMUP && kind != StepKind.COOLDOWN

/** Race day and time trials are what they are; strength and mobility are workouts of their own. */
val RunWorkout.isEditable: Boolean
    get() = type < RunType.TIME_TRIAL

/** The builder type nearest a planned run's. */
private fun draftType(workout: RunWorkout, main: List<RunStep>, repeats: Boolean): RunType = when {
    // Easy running with strides after it.
    workout.type == RunType.EASY && main.any { it.kind == StepKind.STRIDE } -> RunType.STRIDES
    workout.type in RunDraft.TYPES -> workout.type
    workout.type.isLong -> RunType.LONG
    repeats -> RunType.INTERVALS
    else -> RunType.TEMPO
}

/** The distance the builder would ask for; null to leave its usual one. */
private fun draftMiles(workout: RunWorkout, type: RunType, repeated: RunBlock?, easyPace: Int): Double? {
    val once = workout.blocks.filter { it.times == 1 }.flatMap { it.steps }.filter { it.isMain }.mapNotNull { it.miles }
    val walked = workout.type in PACED_EASY && repeated?.steps?.any { it.effort == Effort.WALK } == true
    return when {
        walked -> (workout.estimatedMiles(easyPace) * 2).toInt() / 2.0
        type == RunType.OUT_AND_BACK -> once.firstOrNull()
        else -> once.sum().takeIf { it > 0 }
    }
}

/** The draft with the repeat count and lengths found in [repeated]. */
private fun RunDraft.withRepeat(repeated: RunBlock?): RunDraft {
    if (repeated == null) return this
    val rep = repeated.steps.firstOrNull { it.kind != StepKind.RECOVER }
    val rest = repeated.steps.firstOrNull { it.kind == StepKind.RECOVER }
    return copy(
        reps = repeated.times,
        repMiles = rep?.miles ?: repMiles,
        workSeconds = rep?.seconds ?: workSeconds,
        recoverSeconds = rest?.seconds ?: recoverSeconds,
    )
}

/** The builder's answers that come closest to a planned run, to start editing it from. */
fun draftOf(workout: RunWorkout, easyPace: Int): RunDraft {
    val steps = workout.blocks.flatMap { it.steps }
    val main = steps.filter { it.isMain }
    val repeated = workout.blocks.firstOrNull { block -> block.times > 1 && block.steps.any { it.isMain } }
    val type = draftType(workout, main, repeats = repeated != null)
    val miles = draftMiles(workout, type, repeated, easyPace)
    val once = workout.blocks.filter { it.times == 1 }.flatMap { it.steps }.filter { it.isMain }.mapNotNull { it.miles }
    val base = RunDraft.of(type, null)
    val paced = main.firstOrNull { it.kind == StepKind.RUN && it.pace != null }
    return base.withRepeat(repeated).copy(
        miles = miles ?: base.miles,
        warmUpMiles = steps.filter { it.kind == StepKind.WARMUP }.sumOf { it.miles ?: 0.0 },
        coolDownMiles = steps.filter { it.kind == StepKind.COOLDOWN }.sumOf { it.miles ?: 0.0 },
        finishMiles = if (type == RunType.LONG_FAST_FINISH) once.lastOrNull() ?: base.finishMiles else base.finishMiles,
        paceSeconds = if (type == RunType.LONG_FAST_FINISH) main.lastOrNull()?.pace?.middle else paced?.pace?.middle,
        heartRate = main.firstOrNull { it.heartRateTarget }?.heartRate,
    )
}

/**
 * The planned run after its draft was changed from [initial] to [draft]. Keeping the same type keeps
 * the run's own shape, such as a progressive long run, and applies only what changed. Choosing
 * another type builds the run afresh.
 */
fun editedWorkout(workout: RunWorkout, initial: RunDraft, draft: RunDraft, setup: RunSetup, paces: TrainingPaces): RunWorkout {
    if (draft == initial) return workout
    val runWalked = setup.runWalk != null && workout.type in PACED_EASY
    if (draft.type != initial.type || runWalked || draft.walkRecoveries != initial.walkRecoveries) {
        val type = if (draft.type == initial.type) workout.type else draft.type
        return built(workout, type, draft, setup, paces)
    }
    return workout.copy(blocks = adjusted(workout.blocks, initial, draft))
}

/** [workout] rebuilt from [draft] as a run of [type], with the plan's heart rate and run-walk choices. */
internal fun built(workout: RunWorkout, type: RunType, draft: RunDraft, setup: RunSetup, paces: TrainingPaces): RunWorkout {
    var built = workout.copy(type = type, blocks = draft.blocks())
    val max = setup.maxHeartRate
    if (max != null && draft.heartRate == null) built = HeartRate.apply(built, max, paces, asTarget = false)
    return setup.runWalk?.apply(built) ?: built
}

private fun adjusted(blocks: List<RunBlock>, initial: RunDraft, draft: RunDraft): List<RunBlock> =
    Adjustment(blocks, initial, draft).result()

/** The changes between two drafts, applied to the run's own [blocks]. */
private class Adjustment(private val blocks: List<RunBlock>, private val initial: RunDraft, private val draft: RunDraft) {

    // The stretch that takes up a change of distance: the longest run not inside a repeat.
    private val longest = blocks.filter { it.times == 1 }.flatMap { it.steps }
        .filter { it.isMain && it.miles != null }.maxByOrNull { it.miles ?: 0.0 }
    private val finish = blocks.lastOrNull { block -> block.steps.any { it.kind == StepKind.RUN } }
    private val repeated = blocks.firstOrNull { block -> block.times > 1 && block.steps.any { it.isMain } }

    fun result(): List<RunBlock> {
        val main = blocks.filterNot { block -> block.steps.all { !it.isMain } }.map(::block)
        return end(StepKind.WARMUP, draft.warmUpMiles, initial.warmUpMiles) + main +
            end(StepKind.COOLDOWN, draft.coolDownMiles, initial.coolDownMiles)
    }

    private fun block(block: RunBlock): RunBlock {
        val isRepeat = block === repeated
        val steps = block.steps.map { step ->
            val moved = step.copy(miles = miles(step, block === finish), pace = pace(step, block === finish))
            withHeartRate(if (isRepeat) withRepeat(moved) else moved)
        }
        return RunBlock(steps, if (isRepeat && draft.reps != initial.reps) draft.reps else block.times)
    }

    /** [step]'s distance after a change to the total or to a fast finish. */
    private fun miles(step: RunStep, isFinish: Boolean): Double? {
        var miles = step.miles ?: return null
        val distance = draft.miles - initial.miles
        val takesDistance = draft.type == RunType.OUT_AND_BACK || step === longest
        if (distance != 0.0 && takesDistance) miles = (miles + distance).coerceAtLeast(0.5)
        val finishChange = draft.finishMiles - initial.finishMiles
        if (draft.type == RunType.LONG_FAST_FINISH && abs(finishChange) > 0) {
            // The total stays put: what the finish gains, the easy running gives up.
            miles = (miles + if (isFinish) finishChange else -finishChange).coerceAtLeast(0.5)
        }
        return miles
    }

    private fun pace(step: RunStep, isFinish: Boolean): PaceRange? {
        val old = step.pace
        val from = initial.paceSeconds
        val to = draft.paceSeconds
        // Only the last stretch of a fast finish has the pace being set.
        val untouched = from == to || step.kind != StepKind.RUN || (draft.type == RunType.LONG_FAST_FINISH && !isFinish)
        return when {
            untouched -> old
            to == null -> null
            old != null && from != null -> PaceRange(old.fast + to - from, old.slow + to - from)
            else -> PaceRange(to - 5, to + 5)
        }
    }

    /** A repeated step takes the new repeat distance or times, where those changed. */
    private fun withRepeat(step: RunStep): RunStep {
        if (step.kind == StepKind.RECOVER) {
            val changed = draft.recoverSeconds != initial.recoverSeconds && step.seconds != null
            return if (changed) step.copy(seconds = draft.recoverSeconds) else step
        }
        val miles = if (draft.repMiles != initial.repMiles && step.miles != null) draft.repMiles else step.miles
        val seconds = if (draft.workSeconds != initial.workSeconds && step.seconds != null) draft.workSeconds else step.seconds
        return step.copy(miles = miles, seconds = seconds)
    }

    private fun withHeartRate(step: RunStep): RunStep =
        if (draft.heartRate == initial.heartRate || step.kind != StepKind.RUN) {
            step
        } else {
            step.copy(heartRate = draft.heartRate, heartRateTarget = draft.heartRate != null)
        }

    /** The warm-up or cool-down, resized, added or dropped. */
    private fun end(kind: StepKind, miles: Double, before: Double): List<RunBlock> {
        val held = blocks.filter { block -> block.steps.all { it.kind == kind } }
        if (miles == before) return held
        if (miles <= 0) return emptyList()
        val step = held.firstOrNull()?.steps?.first() ?: RunStep(kind)
        return listOf(RunBlock(listOf(step.copy(miles = miles))))
    }
}
