package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.serialization.Serializable

/** What a workout mainly builds, for choosing one. */
enum class RunCategory(val types: List<RunType>) {
    ENDURANCE(listOf(RunType.EASY, RunType.RECOVERY, RunType.LONG, RunType.LONG_FAST_FINISH)),
    STAMINA(listOf(RunType.TEMPO, RunType.CRUISE, RunType.OUT_AND_BACK, RunType.ONE_ONES, RunType.GEAR_SHIFT)),
    CAPACITY(listOf(RunType.INTERVALS, RunType.FARTLEK, RunType.TRACK_5K, RunType.LADDER)),
    SPEED(listOf(RunType.STRIDES, RunType.BURSTS, RunType.FOUR_TWO_FOUR)),
    STRENGTH(listOf(RunType.HILLS, RunType.HILL_SPRINTS)),
}

/** The answers that make up a single running workout. Which of them matter depends on [type]. */
@Serializable
data class RunDraft(
    val type: RunType = RunType.EASY,
    /** The whole run, the hard middle part of a tempo run, or each way of an out and back. */
    val miles: Double = 3.0,
    val warmUpMiles: Double = 1.0,
    val coolDownMiles: Double = 1.0,
    val reps: Int = 6,
    val repMiles: Double = 0.5,
    /** How long each fast or uphill effort lasts. */
    val workSeconds: Int = 60,
    val recoverSeconds: Int = 90,
    /** The faster end of a fast finish long run. */
    val finishMiles: Double = 2.0,
    /** For beginners: walk, rather than jog, between efforts. */
    val walkRecoveries: Boolean = false,
    /** Seconds per mile for the main running; null to go by effort. */
    val paceSeconds: Int? = null,
    /** For the easy running of a workout: the watch holds to this in place of a pace. */
    val heartRate: HeartRange? = null,
) {
    val hasWarmUp: Boolean get() = type in STRUCTURED

    /** Whether there are recoveries that could be walked. Bursts are walked already. */
    val canWalkRecoveries: Boolean get() = type != RunType.BURSTS && mainBlocks().any { block ->
        block.steps.any { it.kind == StepKind.RECOVER }
    }

    fun blocks(): List<RunBlock> {
        val main = mainBlocks().mapIndexed { index, original ->
            // Only the first part of an easy or long run is easy running.
            val range = heartRate?.takeIf { index == 0 && type in HEART_RATE_TYPES }
            val block = if (range == null) {
                original
            } else {
                original.copy(steps = original.steps.map { it.copy(heartRate = range, heartRateTarget = true) })
            }
            if (!walkRecoveries) return@mapIndexed block
            block.copy(steps = block.steps.map { if (it.kind == StepKind.RECOVER) it.copy(effort = Effort.WALK) else it })
        }
        if (!hasWarmUp) return main
        return listOfNotNull(easy(StepKind.WARMUP, warmUpMiles)) + main + listOfNotNull(easy(StepKind.COOLDOWN, coolDownMiles))
    }

    private fun mainBlocks(): List<RunBlock> {
        // Easy running leaves more room around the target than hard running does.
        val spread = if (type in HARD_PACED) 5 else 20
        val pace = paceSeconds?.let { PaceRange(it - spread, it + spread) }
        val recover = RunStep(StepKind.RECOVER, seconds = recoverSeconds)
        fun run(miles: Double) = RunStep(StepKind.RUN, miles = miles, pace = pace)
        fun paced(times: Int, vararg steps: RunStep) = listOf(block(times, *steps))

        return when (type) {
            RunType.INTERVALS -> paced(reps, run(repMiles), recover)
            RunType.CRUISE -> paced(reps, RunStep(StepKind.RUN, seconds = workSeconds, pace = pace), recover)
            RunType.FARTLEK, RunType.HILLS, RunType.ONE_ONES, RunType.GEAR_SHIFT -> byFeelBlocks(recover)
            RunType.STRIDES, RunType.HILL_SPRINTS -> addOnBlocks(run(miles), recover)
            RunType.LADDER, RunType.TRACK_5K, RunType.FOUR_TWO_FOUR, RunType.BURSTS -> trackBlocks(pace)
            RunType.LONG_FAST_FINISH -> {
                val finish = finishMiles.coerceAtMost(miles - 1.0)
                easyThenQuicker(miles - finish, finish, pace)
            }
            // The same distance each way: easy to the turnaround, then quicker home.
            RunType.OUT_AND_BACK -> easyThenQuicker(miles, miles, pace)
            else -> paced(1, run(miles))
        }
    }

    private fun block(times: Int, vararg steps: RunStep) = RunBlock(steps.toList(), times)

    private fun easyThenQuicker(easyMiles: Double, quickMiles: Double, pace: PaceRange?) = listOf(
        block(1, RunStep(StepKind.RUN, miles = easyMiles, effort = Effort.EASY)),
        block(1, RunStep(StepKind.RUN, miles = quickMiles, pace = pace, effort = Effort.MEDIUM)),
    )

    /** Repeats run by feel. */
    private fun byFeelBlocks(recover: RunStep): List<RunBlock> {
        fun timed(seconds: Int, effort: Effort? = null) = RunStep(StepKind.RUN, seconds = seconds, effort = effort)
        val steps = when (type) {
            RunType.FARTLEK -> listOf(timed(workSeconds), recover)
            RunType.HILLS -> listOf(RunStep(StepKind.HILL, seconds = workSeconds), recover)
            RunType.ONE_ONES -> listOf(timed(60, Effort.FAST), timed(60, Effort.EASY))
            else -> listOf(timed(60, Effort.FAST), timed(60, Effort.MEDIUM), timed(60, Effort.EASY))
        }
        return listOf(RunBlock(steps, reps))
    }

    /** Short bursts added on to an easy run. */
    private fun addOnBlocks(easyRun: RunStep, recover: RunStep): List<RunBlock> {
        val burst = if (type == RunType.STRIDES) {
            RunStep(StepKind.STRIDE, seconds = workSeconds, effort = Effort.FAST)
        } else {
            RunStep(StepKind.HILL, seconds = workSeconds, effort = Effort.ALL_OUT)
        }
        return listOf(block(1, easyRun), block(reps, burst, recover))
    }

    /** The set workouts run on a track. */
    private fun trackBlocks(pace: PaceRange?): List<RunBlock> {
        fun track(meters: Int, effort: Effort) = RunStep(StepKind.RUN, meters = meters, effort = effort)
        fun rest(seconds: Int) = RunStep(StepKind.RECOVER, seconds = seconds)
        return when (type) {
            RunType.LADDER -> LADDER_METERS.flatMapIndexed { index, meters ->
                val rung = block(1, track(meters, Effort.HARD))
                if (index == LADDER_METERS.lastIndex) listOf(rung) else listOf(rung, block(1, rest(5 * 60)))
            }
            RunType.TRACK_5K -> {
                val jog = RunStep(StepKind.RECOVER, meters = 200)
                listOf(
                    block(12, RunStep(StepKind.RUN, meters = 400, pace = pace), jog),
                    block(2, track(200, Effort.HARD), jog),
                )
            }
            RunType.FOUR_TWO_FOUR -> listOf(
                block(4, track(400, Effort.MEDIUM), track(200, Effort.FAST), rest(120)),
                block(2, track(400, Effort.FAST), rest(120)),
                block(4, track(40, Effort.HARD), rest(120)),
            )
            // Four laps of alternating, then a last 200 m.
            else -> listOf(
                block(8, track(100, Effort.ALL_OUT), RunStep(StepKind.RECOVER, meters = 100, effort = Effort.WALK)),
                block(1, track(200, Effort.ALL_OUT)),
            )
        }
    }

    private fun easy(kind: StepKind, miles: Double): RunBlock? =
        if (miles > 0) RunBlock(listOf(RunStep(kind, miles = miles))) else null

    companion object {
        /** The types a heart rate target can be set on. */
        val HEART_RATE_TYPES = setOf(RunType.EASY, RunType.RECOVERY, RunType.LONG, RunType.LONG_FAST_FINISH, RunType.OUT_AND_BACK)

        /** Every type that can be built, listed group by group. */
        val TYPES: List<RunType> get() = RunCategory.entries.flatMap { it.types }

        /** The workouts with a warm up and cool down around them. */
        private val STRUCTURED = setOf(
            RunType.TEMPO, RunType.CRUISE, RunType.INTERVALS, RunType.FARTLEK, RunType.ONE_ONES, RunType.GEAR_SHIFT,
            RunType.HILLS, RunType.LADDER, RunType.TRACK_5K, RunType.FOUR_TWO_FOUR, RunType.BURSTS,
        )
        private val HARD_PACED = setOf(RunType.TEMPO, RunType.CRUISE, RunType.INTERVALS, RunType.TRACK_5K, RunType.OUT_AND_BACK)
        private val LADDER_METERS = listOf(800, 400, 200, 400, 800)

        /** How each type's starting point differs from a plain draft. */
        private val STARTS: Map<RunType, RunDraft.(TrainingPaces?) -> RunDraft> = mapOf(
            RunType.RECOVERY to { paces -> copy(miles = 2.0, paceSeconds = paces?.easy?.slow) },
            RunType.LONG to { paces -> copy(miles = 8.0, paceSeconds = paces?.easy?.middle) },
            RunType.LONG_FAST_FINISH to { paces -> copy(miles = 10.0, paceSeconds = paces?.steady?.middle) },
            RunType.STRIDES to { paces -> copy(reps = 8, workSeconds = 20, paceSeconds = paces?.easy?.middle) },
            RunType.HILL_SPRINTS to { paces -> copy(reps = 8, workSeconds = 10, paceSeconds = paces?.easy?.middle) },
            RunType.TEMPO to { paces -> copy(paceSeconds = paces?.tempo?.middle) },
            RunType.CRUISE to { paces ->
                copy(reps = 2, workSeconds = 8 * 60, recoverSeconds = 180, paceSeconds = paces?.tempo?.middle)
            },
            RunType.INTERVALS to { paces -> copy(recoverSeconds = 120, paceSeconds = paces?.interval?.middle) },
            RunType.TRACK_5K to { paces -> copy(paceSeconds = paces?.interval?.fast) },
            RunType.OUT_AND_BACK to { paces -> copy(miles = 2.0, paceSeconds = paces?.tempo?.middle) },
            RunType.FARTLEK to { _ -> copy(reps = 8) },
            RunType.ONE_ONES to { _ -> copy(reps = 10) },
            RunType.GEAR_SHIFT to { _ -> copy(reps = 6) },
            RunType.HILLS to { _ -> copy(reps = 8, workSeconds = 45) },
            RunType.LADDER to { _ -> this },
            RunType.FOUR_TWO_FOUR to { _ -> this },
            RunType.BURSTS to { _ -> this },
        )

        /** A sensible starting point for [type], at the plan's pace for it when there is a plan. */
        fun of(type: RunType, paces: TrainingPaces?): RunDraft {
            val base = RunDraft(type = type)
            val start = STARTS[type] ?: return base.copy(paceSeconds = paces?.easy?.middle)
            return base.start(paces)
        }
    }
}
