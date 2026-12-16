package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FitnessEvidenceTest {

    private val today = LocalDate(2026, 12, 16)

    private fun run(month: Int, day: Int, miles: Double, seconds: Int, efforts: Map<RecordDistance, Int> = emptyMap()) =
        RunActivity(LocalDateTime(2026, month, day, 8, 0), "Run", miles, seconds, efforts = efforts)

    private val setup = RunSetup(
        raceDate = LocalDate(2027, 4, 1),
        startDate = today,
        weeklyMiles = 20,
        longestRunMiles = 8,
        daysPerWeek = 4,
        longRunDay = 6,
        fitness = Fitness.Race(RaceDistance.TEN_K, 60 * 60),
    )

    @Test
    fun `takes the strongest stretch or whole run of 5K or more`() {
        val runs = listOf(
            run(12, 1, 8.0, 4800, mapOf(RecordDistance.MILE to 300, RecordDistance.TEN_K to 3200)),
            run(12, 5, 3.11, 1600),
        )

        assertEquals(FitnessEvidence(RaceDistance.TEN_K, 3200, LocalDate(2026, 12, 1)), recentFitness(runs, today))
    }

    @Test
    fun `leaves out old runs, short runs and those before the plan's figure`() {
        assertNull(recentFitness(listOf(run(6, 1, 3.11, 1400), run(12, 1, 1.0, 300)), today))
        assertNull(recentFitness(listOf(run(12, 1, 3.11, 1400)), today, after = LocalDate(2026, 12, 1)))
    }

    @Test
    fun `only quicker paces are offered`() {
        val quick = FitnessEvidence(RaceDistance.TEN_K, 50 * 60, today)
        val slow = FitnessEvidence(RaceDistance.TEN_K, 70 * 60, today)

        assertEquals(quick, quickerPaces(setup, quick))
        assertNull(quickerPaces(setup, slow))
        assertNull(quickerPaces(setup, null))
    }
}
