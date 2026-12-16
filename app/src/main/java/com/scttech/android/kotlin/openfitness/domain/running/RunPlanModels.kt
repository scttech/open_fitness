package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

enum class RunType {
    EASY, RECOVERY,
    LONG, LONG_PROGRESSION, LONG_BLOCKS, LONG_RACE_PACE, LONG_FAST_FINISH,
    FARTLEK, HILLS, INTERVALS, TEMPO, RACE_PACE,
    STRIDES, ONE_ONES, GEAR_SHIFT, HILL_SPRINTS, CRUISE, LADDER, TRACK_5K, FOUR_TWO_FOUR, BURSTS,
    OUT_AND_BACK,
    TIME_TRIAL, RACE, GOAL_RUN,

    /** Not runs: one of the profile's own workouts, on the plan's calendar. */
    STRENGTH, MOBILITY;

    val isLong: Boolean get() = this in LONG..LONG_FAST_FINISH
}

enum class StepKind { WARMUP, RUN, RECOVER, COOLDOWN, STRIDE, HILL }

/** How hard a step should feel, for the steps that are not run to a pace. */
enum class Effort { WALK, EASY, MEDIUM, FAST, HARD, ALL_OUT }

private const val METERS_PER_MILE = 1609.344

enum class RaceDistance(val miles: Double) {
    FIVE_K(3.10686),
    TEN_K(6.21371),
    HALF_MARATHON(13.10938),
    MARATHON(26.21875),
}

/** A target pace in seconds per mile; [fast] is the smaller number. */
@Serializable
data class PaceRange(val fast: Int, val slow: Int) {
    val middle: Int get() = (fast + slow) / 2
}

/** One part of a run, measured by [miles], by [meters] (on a track) or by [seconds]. */
@Serializable
data class RunStep(
    val kind: StepKind,
    val miles: Double? = null,
    val seconds: Int? = null,
    val pace: PaceRange? = null,
    val meters: Int? = null,
    val effort: Effort? = null,
    val heartRate: HeartRange? = null,
    /** The watch holds the runner to [heartRate] rather than to [pace]. */
    val heartRateTarget: Boolean = false,
) {
    /** Length in miles, when the step is measured by distance. */
    val distanceMiles: Double? get() = miles ?: meters?.let { it / METERS_PER_MILE }
}

/** [steps] performed [times] in a row. */
@Serializable
data class RunBlock(val steps: List<RunStep>, val times: Int = 1)

data class RunWorkout(
    val date: LocalDate,
    val week: Int,
    val type: RunType,
    val blocks: List<RunBlock>,
    /** The calendar entry of a saved plan's run; 0 before the plan is saved. */
    val eventId: Long = 0,
) {
    /** Distance covered, estimating timed steps at their target pace or [easyPace] seconds per mile. */
    fun estimatedMiles(easyPace: Int): Double = blocks.sumOf { block ->
        block.times * block.steps.sumOf { step ->
            val untargeted = if (step.effort == Effort.WALK) WALK_SECONDS_PER_MILE else easyPace
            step.distanceMiles ?: ((step.seconds ?: 0).toDouble() / (step.pace?.middle ?: untargeted))
        }
    }
}

/** How fit the runner is today, which sets the training paces. */
@Serializable
sealed interface Fitness {
    @Serializable
    data class Race(val distance: RaceDistance, val seconds: Int) : Fitness

    @Serializable
    data class EasyPace(val secondsPerMile: Int) : Fitness
}

/** The runner's answers to the setup questions. */
@Serializable
data class RunSetup(
    /** The day of the race, or the day the plan finishes when there is no race. */
    val raceDate: LocalDate,
    val startDate: LocalDate,
    val weeklyMiles: Int,
    val longestRunMiles: Int,
    val daysPerWeek: Int,
    /** 0 is Monday. */
    val longRunDay: Int,
    val fitness: Fitness,
    /** The finishing time hoped for over [goalDistance]. */
    val goalSeconds: Int? = null,
    /** What the plan trains for. */
    val goalDistance: RaceDistance = RaceDistance.MARATHON,
    /** False when just training: the plan then ends with a run of [goalDistance] on the runner's own. */
    val hasRaceDate: Boolean = true,
    /** The workout scheduled [strengthPerWeek] times a week, if any. */
    val strengthWorkoutId: Long? = null,
    val strengthPerWeek: Int = 0,
    /** A workout scheduled once a week for mobility, if any. */
    val mobilityWorkoutId: Long? = null,
    /** The days the runner can run, 0 being Monday. Empty in plans saved before this was asked. */
    val availableDays: Set<Int> = emptySet(),
    /** False for runners with no hills nearby; fartlek takes the place of hill repeats. */
    val includeHills: Boolean = true,
    /** Breaks up easy and long runs with walking. */
    val runWalk: RunWalk? = null,
    /** Null leaves heart rate out of the plan. */
    val maxHeartRate: Int? = null,
    val heartRateTargets: Boolean = false,
    /** When [fitness] was last confirmed; only efforts since then are offered in its place. */
    val fitnessDate: LocalDate? = null,
)
