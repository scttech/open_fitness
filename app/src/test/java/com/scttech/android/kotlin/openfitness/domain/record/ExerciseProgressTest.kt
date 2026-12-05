package com.scttech.android.kotlin.openfitness.domain.record

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

class ExerciseProgressTest {

    private val start = Instant.parse("2026-10-01T10:00:00Z")
    private fun set(name: String, reps: Int, kg: Double? = null, at: Instant = start) = LoggedSet(name, reps, kg, at, "s$at")
    private fun series(vararg sets: LoggedSet) = ExerciseProgress.seriesFor("Push-Up", sets.toList(), TimeZone.UTC)

    @Test
    fun bodyweightOnlyHistoryHasOnlyRepMetrics() {
        val s = series(set("Push-Up", 10), set("Push-Up", 12), set("Push-Up", 15, at = start + 2.days))
        assertEquals(listOf(ProgressMetric.BEST_SET_REPS, ProgressMetric.TOTAL_REPS), s.keys.toList())
        assertEquals(
            listOf(ProgressPoint(LocalDate(2026, 10, 1), 12.0), ProgressPoint(LocalDate(2026, 10, 3), 15.0)),
            s.getValue(ProgressMetric.BEST_SET_REPS),
        )
        assertEquals(listOf(22.0, 15.0), s.getValue(ProgressMetric.TOTAL_REPS).map { it.value })
    }

    @Test
    fun twoSessionsOnOneDayCombineIntoOnePoint() {
        val s = series(set("Push-Up", 10), set("Push-Up", 14, at = start + 5.hours))
        assertEquals(listOf(14.0), s.getValue(ProgressMetric.BEST_SET_REPS).map { it.value })
        assertEquals(listOf(24.0), s.getValue(ProgressMetric.TOTAL_REPS).map { it.value })
    }

    @Test
    fun weightedSetsFeedTheWeightMetrics() {
        val s = series(set("Push-Up", 5, kg = 20.0), set("Push-Up", 3, kg = 25.0), set("Push-Up", 20, kg = 10.0))
        assertEquals(
            listOf(ProgressMetric.ESTIMATED_ONE_REP_MAX, ProgressMetric.TOP_WEIGHT, ProgressMetric.VOLUME),
            s.keys.toList(),
        )
        assertEquals(27.5, s.getValue(ProgressMetric.ESTIMATED_ONE_REP_MAX).single().value, 1e-9) // 25 × 1.1; the 20-rep set is not estimated
        assertEquals(25.0, s.getValue(ProgressMetric.TOP_WEIGHT).single().value, 0.0)
        assertEquals(375.0, s.getValue(ProgressMetric.VOLUME).single().value, 1e-9) // 100 + 75 + 200
    }

    @Test
    fun otherExercisesAreIgnoredAndNamesMatchLoosely() {
        val s = series(set(" PUSH-UP", 9), set("Squat", 50))
        assertEquals(listOf(9.0), s.getValue(ProgressMetric.BEST_SET_REPS).map { it.value })
    }

    @Test
    fun noHistoryMeansNoSeries() {
        assertEquals(emptyMap<ProgressMetric, List<ProgressPoint>>(), series())
    }
}
