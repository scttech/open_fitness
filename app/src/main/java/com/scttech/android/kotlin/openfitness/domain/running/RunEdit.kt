package com.scttech.android.kotlin.openfitness.domain.running

import kotlin.math.abs

/** The types that are easy running, and so may be broken up with walking. */
private val PACED_EASY = setOf(RunType.EASY, RunType.RECOVERY) + RunType.entries.filter { it.isLong }

private val RunStep.isMain: Boolean get() = kind != StepKind.WARMUP && kind != StepKind.COOLDOWN

/** Race day and time trials are what they are; strength and mobility are workouts of their own. */
val RunWorkout.isEditable: Boolean
    get() = type < RunType.TIME_TRIAL

/** The builder's answers that come closest to a planned run, to start editing it from. */
fun draftOf(workout: RunWorkout, easyPace: Int): RunDraft {
    val steps = workout.blocks.flatMap { it.steps }
    val main = steps.filter { it.isMain }
    val repeated = workout.blocks.firstOrNull { block -> block.times > 1 && block.steps.any { it.isMain } }
    val rep = repeated?.steps?.firstOrNull { it.kind != StepKind.RECOVER }
    val type = when {
        // Easy running with strides after it.
        workout.type == RunType.EASY && main.any { it.kind == StepKind.STRIDE } -> RunType.STRIDES
        workout.type in RunDraft.TYPES -> workout.type
        workout.type.isLong -> RunType.LONG
        repeated != null -> RunType.INTERVALS
        else -> RunType.TEMPO
    }
    val once = workout.blocks.filter { it.times == 1 }.flatMap { it.steps }.filter { it.isMain }.mapNotNull { it.miles }
    val miles = when {
        workout.type in PACED_EASY && repeated?.steps?.any { it.effort == Effort.WALK } == true ->
            (workout.estimatedMiles(easyPace) * 2).toInt() / 2.0
        type == RunType.OUT_AND_BACK -> once.firstOrNull()
        else -> once.sum().takeIf { it > 0 }
    }
    val base = RunDraft.of(type, null)
    val paced = main.firstOrNull { it.kind == StepKind.RUN && it.pace != null }
    return base.copy(
        miles = miles ?: base.miles,
        warmUpMiles = steps.filter { it.kind == StepKind.WARMUP }.sumOf { it.miles ?: 0.0 },
        coolDownMiles = steps.filter { it.kind == StepKind.COOLDOWN }.sumOf { it.miles ?: 0.0 },
        reps = repeated?.times ?: base.reps,
        repMiles = rep?.miles ?: base.repMiles,
        workSeconds = rep?.seconds ?: base.workSeconds,
        recoverSeconds = repeated?.steps?.firstOrNull { it.kind == StepKind.RECOVER }?.seconds ?: base.recoverSeconds,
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
        var built = workout.copy(type = type, blocks = draft.blocks())
        val max = setup.maxHeartRate
        if (max != null && draft.heartRate == null) built = HeartRate.apply(built, max, paces, asTarget = false)
        return setup.runWalk?.apply(built) ?: built
    }
    return workout.copy(blocks = adjusted(workout.blocks, initial, draft))
}

private fun adjusted(blocks: List<RunBlock>, initial: RunDraft, draft: RunDraft): List<RunBlock> {
    // The stretch that takes up a change of distance: the longest run not inside a repeat.
    val longest = blocks.filter { it.times == 1 }.flatMap { it.steps }
        .filter { it.isMain && it.miles != null }.maxByOrNull { it.miles ?: 0.0 }
    val finish = blocks.lastOrNull { block -> block.steps.any { it.kind == StepKind.RUN } }
    val repeated = blocks.firstOrNull { block -> block.times > 1 && block.steps.any { it.isMain } }
    val distance = draft.miles - initial.miles
    val finishChange = draft.finishMiles - initial.finishMiles
    val from = initial.paceSeconds
    val to = draft.paceSeconds

    fun pace(step: RunStep, isFinish: Boolean): PaceRange? {
        val old = step.pace
        if (from == to || step.kind != StepKind.RUN) return old
        // Only the last stretch of a fast finish has the pace being set.
        if (draft.type == RunType.LONG_FAST_FINISH && !isFinish) return old
        return when {
            to == null -> null
            old != null && from != null -> PaceRange(old.fast + to - from, old.slow + to - from)
            else -> PaceRange(to - 5, to + 5)
        }
    }

    val main = blocks.filterNot { block -> block.steps.all { !it.isMain } }.map { block ->
        val isRepeat = block === repeated
        val steps = block.steps.map { step ->
            var miles = step.miles
            var seconds = step.seconds
            if (miles != null && distance != 0.0) {
                val eachWay = draft.type == RunType.OUT_AND_BACK
                if (eachWay || step === longest) miles = (miles + distance).coerceAtLeast(0.5)
            }
            if (draft.type == RunType.LONG_FAST_FINISH && miles != null && abs(finishChange) > 0) {
                // The total stays put: what the finish gains, the easy running gives up.
                miles = (miles + if (block === finish) finishChange else -finishChange).coerceAtLeast(0.5)
            }
            if (isRepeat && step.kind != StepKind.RECOVER) {
                if (draft.repMiles != initial.repMiles && miles != null) miles = draft.repMiles
                if (draft.workSeconds != initial.workSeconds && seconds != null) seconds = draft.workSeconds
            }
            if (isRepeat && step.kind == StepKind.RECOVER && draft.recoverSeconds != initial.recoverSeconds && seconds != null) {
                seconds = draft.recoverSeconds
            }
            val changed = step.copy(miles = miles, seconds = seconds, pace = pace(step, block === finish))
            when {
                draft.heartRate == initial.heartRate || !step.isMain || step.kind != StepKind.RUN -> changed
                else -> changed.copy(heartRate = draft.heartRate, heartRateTarget = draft.heartRate != null)
            }
        }
        RunBlock(steps, if (isRepeat && draft.reps != initial.reps) draft.reps else block.times)
    }

    fun end(kind: StepKind, miles: Double, before: Double): List<RunBlock> {
        val held = blocks.filter { block -> block.steps.all { it.kind == kind } }
        if (miles == before) return held
        if (miles <= 0) return emptyList()
        val step = held.firstOrNull()?.steps?.first() ?: RunStep(kind)
        return listOf(RunBlock(listOf(step.copy(miles = miles))))
    }
    return end(StepKind.WARMUP, draft.warmUpMiles, initial.warmUpMiles) + main +
        end(StepKind.COOLDOWN, draft.coolDownMiles, initial.coolDownMiles)
}
