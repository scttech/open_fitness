package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlin.math.roundToInt
import kotlin.math.abs

/** Why a run would stand in for the planned one. */
enum class SwapReason {
    AS_PLANNED,
    SPEED_BY_FEEL,
    ON_HILLS,
    SHORT_TEMPO,
    ON_REPS,
    BROKEN_TEMPO,
    OUT_AND_BACK,
    STEADY_TEMPO,
    RELAXED_LONG,
    EASIER,
    PLAIN_EASY,
}

data class RunAlternative(val run: RunWorkout, val reason: SwapReason)

/** A kind of run to swap to, and why. */
private typealias Swap = Pair<RunType, SwapReason>

private val FOR_REPS = listOf(
    RunType.FARTLEK to SwapReason.SPEED_BY_FEEL,
    RunType.HILLS to SwapReason.ON_HILLS,
    RunType.TEMPO to SwapReason.SHORT_TEMPO,
)
private val FOR_SPEED_PLAY = listOf(
    RunType.INTERVALS to SwapReason.ON_REPS,
    RunType.FARTLEK to SwapReason.SPEED_BY_FEEL,
    RunType.HILLS to SwapReason.ON_HILLS,
)
private val FOR_TEMPO = listOf(
    RunType.TEMPO to SwapReason.STEADY_TEMPO,
    RunType.CRUISE to SwapReason.BROKEN_TEMPO,
    RunType.OUT_AND_BACK to SwapReason.OUT_AND_BACK,
)
private val FOR_LONG = listOf(RunType.LONG to SwapReason.RELAXED_LONG)
private val FOR_EASY = listOf(RunType.RECOVERY to SwapReason.EASIER)
private val FOR_RECOVERY = listOf(RunType.EASY to SwapReason.PLAIN_EASY)

private val SPEED_PLAY = setOf(
    RunType.FARTLEK, RunType.ONE_ONES, RunType.GEAR_SHIFT, RunType.HILLS, RunType.HILL_SPRINTS, RunType.BURSTS,
)
private val REPS = setOf(RunType.INTERVALS, RunType.TRACK_5K, RunType.LADDER, RunType.FOUR_TWO_FOUR)
private val SUSTAINED = setOf(RunType.TEMPO, RunType.CRUISE, RunType.OUT_AND_BACK, RunType.RACE_PACE)

private fun swapsFor(type: RunType): List<Swap> = when {
    type.isLong -> FOR_LONG
    type in REPS -> FOR_REPS
    type in SPEED_PLAY -> FOR_SPEED_PLAY
    type in SUSTAINED -> FOR_TEMPO
    type == RunType.RECOVERY -> FOR_RECOVERY
    else -> FOR_EASY
}

private const val MAX_RECOVERY_MILES = 3.0
private const val MAX_TEMPO_MILES = 6.0
private val REP_RANGE = 3..15
private val CRUISE_RANGE = 2..5

/**
 * Runs that train much the same thing as [workout] over about the same distance, after the plan's own
 * run for that day if it has since been changed. None for runs that can't be edited.
 */
fun alternativesFor(workout: RunWorkout, setup: RunSetup, paces: TrainingPaces): List<RunAlternative> {
    if (!workout.isEditable) return emptyList()
    val planned = (RunningPlanGenerator.generate(setup) as? PlanResult.Success)?.workouts
        ?.firstOrNull { it.date == workout.date && it.isEditable }
        ?.takeIf { it.type != workout.type || it.blocks != workout.blocks }
        ?.copy(eventId = workout.eventId)
    val miles = workout.estimatedMiles(paces.easy.middle)
    val swaps = swapsFor(workout.type)
        .filter { (type, _) -> type != workout.type || type.isLong }
        .filter { (type, _) -> type != RunType.HILLS || setup.includeHills }
        .map { (type, reason) ->
            RunAlternative(built(workout, type, draftFor(type, miles, paces), setup, paces), reason)
        }
        // Some kinds only go so long, and would fall well short of a big day.
        .filter { it.reason == SwapReason.EASIER || isAboutAsLong(it.run.estimatedMiles(paces.easy.middle), miles) }
        .filter { it.run.blocks != workout.blocks }
    return listOfNotNull(planned?.let { RunAlternative(it, SwapReason.AS_PLANNED) }) + swaps
}

private fun isAboutAsLong(miles: Double, planned: Double) = abs(miles - planned) <= maxOf(1.5, planned / 4)

/** A [type] run sized to come to about [miles] in all. */
private fun draftFor(type: RunType, miles: Double, paces: TrainingPaces): RunDraft {
    val draft = RunDraft.of(type, paces)
    val warmAndCool = if (draft.hasWarmUp) draft.warmUpMiles + draft.coolDownMiles else 0.0
    return when (type) {
        RunType.LONG, RunType.EASY -> draft.copy(miles = half(miles))
        RunType.RECOVERY -> draft.copy(miles = half(miles).coerceAtMost(MAX_RECOVERY_MILES))
        RunType.OUT_AND_BACK -> draft.copy(miles = half(miles / 2).coerceAtMost(MAX_TEMPO_MILES / 2))
        RunType.TEMPO -> draft.copy(miles = half(miles - warmAndCool).coerceAtMost(MAX_TEMPO_MILES))
        RunType.CRUISE -> draft.withRepsFor(miles, paces, CRUISE_RANGE)
        else -> draft.withRepsFor(miles, paces, REP_RANGE)
    }
}

/** As many repeats as bring the whole run nearest to [miles]. */
private fun RunDraft.withRepsFor(miles: Double, paces: TrainingPaces, range: IntRange): RunDraft {
    fun length(reps: Int) = RunWorkout(SIZING_DATE, 1, type, copy(reps = reps).blocks()).estimatedMiles(paces.easy.middle)
    val perRep = length(range.first + 1) - length(range.first)
    val reps = if (perRep > 0) range.first + ((miles - length(range.first)) / perRep).roundToInt() else reps
    return copy(reps = reps.coerceIn(range.first, range.last))
}

/** To the nearest half mile, and at least one. */
private fun half(miles: Double): Double = ((miles * 2).roundToInt() / 2.0).coerceAtLeast(1.0)

/** A length does not depend on when a run is. */
private val SIZING_DATE = LocalDate(2000, 1, 1)
