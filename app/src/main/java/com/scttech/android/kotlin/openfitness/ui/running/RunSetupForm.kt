package com.scttech.android.kotlin.openfitness.ui.running

import com.scttech.android.kotlin.openfitness.domain.running.Fitness
import com.scttech.android.kotlin.openfitness.domain.running.HeartRate
import com.scttech.android.kotlin.openfitness.domain.running.HistorySuggestion
import com.scttech.android.kotlin.openfitness.domain.running.RaceDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunSetup
import com.scttech.android.kotlin.openfitness.domain.running.RunWalk
import com.scttech.android.kotlin.openfitness.domain.running.RunningPlanGenerator
import kotlin.math.min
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
    /** The days the runner can run, 0 being Monday. */
    val availableDays: Set<Int> = setOf(1, 3, 5, 6),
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
    val includeHills: Boolean = true,
    val runWalk: RunWalk? = null,
    /** Optional: blank leaves heart rate out. */
    val maxHeartRate: String = "",
    val heartRateTargets: Boolean = false,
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

    /** How many runs a week can be asked for with the days ticked. */
    val runsPerWeekRange: IntRange get() = MIN_RUNS..min(MAX_RUNS, availableDays.size)

    /** [daysPerWeek] kept within [runsPerWeekRange]. */
    val runsPerWeek: Int get() = daysPerWeek.coerceAtMost(runsPerWeekRange.last).coerceAtLeast(MIN_RUNS)

    /** Ticks or unticks a day, moving the long run if its day is taken away. */
    fun toggleDay(day: Int): RunSetupForm {
        val days = if (day in availableDays) availableDays - day else availableDays + day
        val long = if (longRunDay in days) longRunDay else days.maxOrNull() ?: longRunDay
        return copy(availableDays = days, longRunDay = long)
    }

    val parsedMaxHeartRate: Int? get() = maxHeartRate.toIntOrNull()?.takeIf { it in HeartRate.PLAUSIBLE_MAX }

    val maxHeartRateInvalid: Boolean get() = maxHeartRate.isNotBlank() && parsedMaxHeartRate == null

    /** Takes the answers the run history can give, leaving the rest and any race time it lacks. */
    fun filledFrom(history: HistorySuggestion) = copy(
        weeklyMiles = history.weeklyMiles.toString(),
        longestRunMiles = history.longestRunMiles.toString(),
        daysPerWeek = history.daysPerWeek,
        availableDays = history.availableDays,
        longRunDay = history.longRunDay,
        maxHeartRate = history.maxHeartRate?.toString() ?: maxHeartRate,
        useRaceTime = history.effort != null || useRaceTime,
        raceDistance = history.effort?.distance ?: raceDistance,
        raceSeconds = history.effort?.seconds ?: raceSeconds,
    )

    fun toSetup(): RunSetup? {
        if (availableDays.size < MIN_RUNS) return null
        return RunSetup(
            raceDate = endDate ?: return null,
            startDate = startDate,
            weeklyMiles = weeklyMiles.toIntOrNull()?.takeIf { it in 0..150 } ?: return null,
            longestRunMiles = longestRunMiles.toIntOrNull()?.takeIf { it in 0..30 } ?: return null,
            daysPerWeek = runsPerWeek,
            availableDays = availableDays,
            longRunDay = longRunDay,
            fitness = fitness ?: return null,
            goalSeconds = goalSeconds,
            goalDistance = goalDistance,
            hasRaceDate = hasRaceDate,
            strengthWorkoutId = strengthWorkoutId,
            strengthPerWeek = if (strengthWorkoutId == null) 0 else strengthPerWeek,
            mobilityWorkoutId = mobilityWorkoutId,
            includeHills = includeHills,
            runWalk = runWalk,
            maxHeartRate = parsedMaxHeartRate,
            heartRateTargets = heartRateTargets && parsedMaxHeartRate != null,
        )
    }

    companion object {
        const val MIN_RUNS = 3

        /** A day of rest is kept even when every day is free. */
        const val MAX_RUNS = 6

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
                // Plans saved before the days were asked start from the usual layout for their count.
                availableDays = setup.availableDays.ifEmpty {
                    when (setup.daysPerWeek) {
                        3 -> listOf(0, 2, 4)
                        4 -> listOf(0, 2, 3, 5)
                        5 -> listOf(0, 1, 2, 3, 5)
                        else -> listOf(0, 1, 2, 3, 4, 6)
                    }.map { (setup.longRunDay + it) % 7 }.toSet()
                },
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
                includeHills = setup.includeHills,
                runWalk = setup.runWalk,
                maxHeartRate = setup.maxHeartRate?.toString().orEmpty(),
                heartRateTargets = setup.heartRateTargets,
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
