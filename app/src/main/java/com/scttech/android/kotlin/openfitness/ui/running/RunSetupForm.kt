package com.scttech.android.kotlin.openfitness.ui.running

import com.scttech.android.kotlin.openfitness.domain.running.Fitness
import com.scttech.android.kotlin.openfitness.domain.running.RaceDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunningPlanGenerator
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** The setup answers as typed; [toSetup] is null until they are all usable. */
data class RunSetupForm(
    val hasRaceDate: Boolean = true,
    val raceDate: LocalDate? = null,
    /** Length of a plan without a race date; null takes the usual length for the distance. */
    val planWeeks: Int? = null,
    val startDate: LocalDate,
    val weeklyMiles: String = "",
    val longestRunMiles: String = "",
    val daysPerWeek: Int = 4,
    val longRunDay: Int = 6,
    val useRaceTime: Boolean = true,
    val raceDistance: RaceDistance = RaceDistance.TEN_K,
    val raceSeconds: Int? = null,
    val easyPaceSeconds: Int? = null,
    val goalSeconds: Int? = null,
    val goalDistance: RaceDistance = RaceDistance.MARATHON,
    val strengthWorkoutId: Long? = null,
    val strengthPerWeek: Int = 2,
    val mobilityWorkoutId: Long? = null,
) {
    /** [planWeeks] kept within what the chosen distance allows. */
    val weeks: Int
        get() = (planWeeks ?: RunningPlanGenerator.defaultWeeks(goalDistance))
            .coerceIn(RunningPlanGenerator.weekRange(goalDistance))

    /** The race date, or the day a plan without one would finish. */
    val endDate: LocalDate?
        get() = if (hasRaceDate) raceDate else RunningPlanGenerator.endDate(startDate, weeks, longRunDay)

    val fitness: Fitness?
        get() = if (useRaceTime) {
            raceSeconds?.let { Fitness.Race(raceDistance, it) }
        } else {
            easyPaceSeconds?.let { Fitness.EasyPace(it) }
        }

    /** A time for one distance means nothing for another, so changing distance clears it. */
    fun withRaceDistance(distance: RaceDistance) =
        if (distance == raceDistance) this else copy(raceDistance = distance, raceSeconds = null)

    fun withGoalDistance(distance: RaceDistance) =
        if (distance == goalDistance) this else copy(goalDistance = distance, goalSeconds = null)

    fun toSetup(): RunSetup? {
        return RunSetup(
            raceDate = endDate ?: return null,
            startDate = startDate,
            weeklyMiles = weeklyMiles.toIntOrNull()?.takeIf { it in 0..150 } ?: return null,
            longestRunMiles = longestRunMiles.toIntOrNull()?.takeIf { it in 0..30 } ?: return null,
            daysPerWeek = daysPerWeek,
            longRunDay = longRunDay,
            fitness = fitness ?: return null,
            goalSeconds = goalSeconds,
            goalDistance = goalDistance,
            hasRaceDate = hasRaceDate,
            strengthWorkoutId = strengthWorkoutId,
            strengthPerWeek = if (strengthWorkoutId == null) 0 else strengthPerWeek,
            mobilityWorkoutId = mobilityWorkoutId,
        )
    }

    companion object {
        fun blank(today: LocalDate) = RunSetupForm(startDate = today.plus(7 - today.dayOfWeek.ordinal, DateTimeUnit.DAY))

        fun from(setup: RunSetup): RunSetupForm {
            val race = setup.fitness as? Fitness.Race
            val pace = setup.fitness as? Fitness.EasyPace
            return RunSetupForm(
                hasRaceDate = setup.hasRaceDate,
                raceDate = setup.raceDate.takeIf { setup.hasRaceDate },
                planWeeks = RunningPlanGenerator.weeksBetween(setup.startDate, setup.raceDate).takeUnless { setup.hasRaceDate },
                startDate = setup.startDate,
                weeklyMiles = setup.weeklyMiles.toString(),
                longestRunMiles = setup.longestRunMiles.toString(),
                daysPerWeek = setup.daysPerWeek,
                longRunDay = setup.longRunDay,
                useRaceTime = race != null,
                raceDistance = race?.distance ?: RaceDistance.TEN_K,
                raceSeconds = race?.seconds,
                easyPaceSeconds = pace?.secondsPerMile,
                goalSeconds = setup.goalSeconds,
                goalDistance = setup.goalDistance,
                strengthWorkoutId = setup.strengthWorkoutId,
                strengthPerWeek = setup.strengthPerWeek.takeIf { it > 0 } ?: 2,
                mobilityWorkoutId = setup.mobilityWorkoutId,
            )
        }

        /** "h:mm:ss" from an hour up, otherwise "m:ss". */
        fun formatTime(seconds: Int): String {
            val hours = seconds / 3600
            val minutes = seconds / 60 % 60
            val rest = (seconds % 60).toString().padStart(2, '0')
            return if (hours > 0) "$hours:${minutes.toString().padStart(2, '0')}:$rest" else "$minutes:$rest"
        }
    }
}
