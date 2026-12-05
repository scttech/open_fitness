package com.scttech.android.kotlin.openfitness.domain.record

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/** What a progress chart can plot for one exercise; weight metrics are kilograms, converted for display. */
enum class ProgressMetric(val label: String, val isWeight: Boolean) {
    BEST_SET_REPS("Best set", isWeight = false),
    TOTAL_REPS("Total reps", isWeight = false),
    ESTIMATED_ONE_REP_MAX("Est. 1-rep max", isWeight = true),
    TOP_WEIGHT("Top weight", isWeight = true),
    VOLUME("Volume", isWeight = true),
}

/** One day's value of a [ProgressMetric]. */
data class ProgressPoint(val date: LocalDate, val value: Double)

/**
 * Per-day series for an exercise's progress chart. Days, not sessions: two sessions on one day would share
 * an x position, so they are combined - bests take the day's best, totals add up.
 */
object ExerciseProgress {

    /**
     * Every metric with at least one point, in [ProgressMetric] order. Bodyweight sets feed the rep metrics and
     * weighted sets the weight metrics, so an exercise done both ways gets both.
     */
    fun seriesFor(
        exerciseName: String,
        sets: List<LoggedSet>,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Map<ProgressMetric, List<ProgressPoint>> {
        val key = exerciseName.trim().lowercase()
        val byDay = sets.filter { it.exerciseName.trim().lowercase() == key }
            .groupBy { it.performedAt.toLocalDateTime(timeZone).date }
            .toSortedMap()
        val series = linkedMapOf<ProgressMetric, MutableList<ProgressPoint>>()
        fun add(metric: ProgressMetric, date: LocalDate, value: Double?) {
            if (value != null) series.getOrPut(metric) { mutableListOf() } += ProgressPoint(date, value)
        }
        for ((date, daySets) in byDay) {
            val bodyweight = daySets.filter { it.weightKg == null }
            val weighted = daySets.filter { it.weightKg != null }
            add(ProgressMetric.BEST_SET_REPS, date, bodyweight.maxOfOrNull { it.reps }?.toDouble())
            add(ProgressMetric.TOTAL_REPS, date, bodyweight.takeIf { it.isNotEmpty() }?.sumOf { it.reps }?.toDouble())
            add(
                ProgressMetric.ESTIMATED_ONE_REP_MAX, date,
                weighted.filter { it.reps <= MAX_REPS_FOR_ESTIMATE }
                    .maxOfOrNull { PersonalRecords.estimatedOneRepMaxKg(it.weightKg!!, it.reps) },
            )
            add(ProgressMetric.TOP_WEIGHT, date, weighted.maxOfOrNull { it.weightKg!! })
            add(ProgressMetric.VOLUME, date, weighted.takeIf { it.isNotEmpty() }?.sumOf { it.weightKg!! * it.reps })
        }
        return ProgressMetric.entries.mapNotNull { metric -> series[metric]?.let { metric to it.toList() } }.toMap()
    }
}
