package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlin.math.roundToInt

/** Plan setup answers worked out from what the runner has been doing. */
data class HistorySuggestion(
    val weeklyMiles: Int,
    val longestRunMiles: Int,
    val daysPerWeek: Int,
    /** 0 is Monday. */
    val availableDays: Set<Int>,
    val longRunDay: Int,
    /** The latest recent race, if one is recognisable. */
    val race: Fitness.Race?,
    val maxHeartRate: Int?,
)

data class WeekMiles(val weekStart: LocalDate, val miles: Double)

data class MonthRunning(
    /** The first of the month. */
    val month: LocalDate,
    val secondsPerMile: Int,
    val avgHeartRate: Int?,
    /** Meters covered for each heartbeat: rises as fitness does. */
    val metersPerBeat: Double?,
)

/** How many recent runs stayed easy by heart rate. */
data class EasyRuns(val easy: Int, val total: Int, val ceiling: Int)

data class BestTime(val distance: RaceDistance, val seconds: Int, val date: LocalDate)

data class RunningStats(
    val runs: Int,
    val totalMiles: Double,
    /** Average over the last four weeks. */
    val recentWeeklyMiles: Double,
    /** In the last year. */
    val longestMiles: Double,
    /** Fastest whole runs of each race distance. */
    val bests: List<BestTime>,
    val weeks: List<WeekMiles>,
    val months: List<MonthRunning>,
    /** Null without heart rate data. */
    val maxHeartRate: Int?,
    val easyRuns: EasyRuns?,
)

object RunHistory {

    private const val SUGGESTION_WEEKS = 8
    private const val HABIT_WEEKS = 26
    private const val CHART_WEEKS = 12
    private const val METERS_PER_MILE = 1609.344

    /** Null when there are no runs recent enough to say anything about. */
    fun suggest(activities: List<RunActivity>, today: LocalDate): HistorySuggestion? {
        val recent = activities.since(today, SUGGESTION_WEEKS)
        if (recent.isEmpty()) return null
        val habit = activities.since(today, HABIT_WEEKS)
        val days = (recent.size.toDouble() / SUGGESTION_WEEKS).roundToInt().coerceIn(3, 6)

        val byDay = habit.groupBy { it.startedAt.date.dayOfWeek.ordinal }
        // The most used days, topped up with any others if there are too few.
        val usual = byDay.keys.sortedByDescending { byDay.getValue(it).size }
        val available = (usual + listOf(1, 3, 5, 6, 0, 2, 4)).distinct().take(days)
        // The long run goes on whichever of those days the runs have been longest.
        val longDay = available.maxBy { day -> byDay[day]?.map { it.miles }?.average() ?: 0.0 }

        val race = habit.sortedByDescending { it.startedAt }
            .filter { it.title.contains("race", ignoreCase = true) }
            .firstNotNullOfOrNull { run -> raceDistanceOf(run)?.let { Fitness.Race(it, run.seconds) } }

        return HistorySuggestion(
            weeklyMiles = (recent.sumOf { it.miles } / SUGGESTION_WEEKS).roundToInt(),
            longestRunMiles = recent.maxOf { it.miles }.roundToInt(),
            daysPerWeek = days,
            availableDays = available.toSet(),
            longRunDay = longDay,
            race = race,
            maxHeartRate = maxHeartRate(activities, today),
        )
    }

    /**
     * The highest heart rate the recent runs support. The top two readings are passed over, as wrist
     * sensors throw the odd spike. Null with too little data.
     */
    fun maxHeartRate(activities: List<RunActivity>, today: LocalDate): Int? = activities
        .since(today, 2 * 52)
        .mapNotNull { run -> run.maxHeartRate?.takeIf { it in HeartRate.PLAUSIBLE_MAX } }
        .sortedDescending()
        .getOrNull(2)

    fun stats(activities: List<RunActivity>, today: LocalDate): RunningStats {
        val max = maxHeartRate(activities, today)
        val recentRates = activities.since(today, SUGGESTION_WEEKS).mapNotNull { it.avgHeartRate }
        val thisWeek = today.monday()
        val weeks = (CHART_WEEKS - 1 downTo 0).map { ago ->
            val start = thisWeek.minus(ago, DateTimeUnit.WEEK)
            val end = start.plus(1, DateTimeUnit.WEEK)
            WeekMiles(start, activities.filter { it.startedAt.date >= start && it.startedAt.date < end }.sumOf { it.miles })
        }
        val yearAgo = today.minus(1, DateTimeUnit.YEAR)
        val months = activities.filter { it.startedAt.date > yearAgo }
            .groupBy { LocalDate(it.startedAt.year, it.startedAt.month, 1) }
            .toSortedMap()
            .map { (month, runs) ->
                val rates = runs.mapNotNull { it.avgHeartRate }
                MonthRunning(
                    month = month,
                    secondsPerMile = (runs.sumOf { it.seconds } / runs.sumOf { it.miles }).roundToInt(),
                    avgHeartRate = if (rates.isEmpty()) null else rates.average().roundToInt(),
                    metersPerBeat = metersPerBeat(runs),
                )
            }
        val bests = RaceDistance.entries.mapNotNull { distance ->
            activities.filter { raceDistanceOf(it) == distance }
                .minByOrNull { it.seconds }
                ?.let { BestTime(distance, it.seconds, it.startedAt.date) }
        }
        return RunningStats(
            runs = activities.size,
            totalMiles = activities.sumOf { it.miles },
            recentWeeklyMiles = activities.since(today, 4).sumOf { it.miles } / 4,
            longestMiles = activities.filter { it.startedAt.date > yearAgo }.maxOfOrNull { it.miles } ?: 0.0,
            bests = bests,
            weeks = weeks,
            months = months,
            maxHeartRate = max,
            easyRuns = if (max == null || recentRates.isEmpty()) null else {
                val ceiling = HeartRate.easyCeiling(max)
                EasyRuns(recentRates.count { it <= ceiling }, recentRates.size, ceiling)
            },
        )
    }

    private fun metersPerBeat(runs: List<RunActivity>): Double? {
        val measured = runs.filter { it.avgHeartRate != null }
        val beats = measured.sumOf { (it.avgHeartRate ?: 0) * it.seconds / 60.0 }
        return if (beats > 0) measured.sumOf { it.miles } * METERS_PER_MILE / beats else null
    }

    /** A watch rarely measures a course exactly, and tends to read long. */
    private fun raceDistanceOf(run: RunActivity): RaceDistance? =
        RaceDistance.entries.firstOrNull { run.miles >= it.miles * 0.99 && run.miles <= it.miles * 1.04 }

    private fun List<RunActivity>.since(today: LocalDate, weeks: Int): List<RunActivity> {
        val from = today.minus(weeks, DateTimeUnit.WEEK)
        return filter { it.startedAt.date > from && it.startedAt.date <= today }
    }

    private fun LocalDate.monday(): LocalDate = minus(dayOfWeek.ordinal, DateTimeUnit.DAY)
}
