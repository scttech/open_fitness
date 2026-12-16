package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanProgressTest {

    // A Monday.
    private val monday = LocalDate(2026, 12, 14)
    private val setup = RunSetup(
        raceDate = LocalDate(2027, 3, 14),
        startDate = monday,
        weeklyMiles = 20,
        longestRunMiles = 8,
        daysPerWeek = 4,
        longRunDay = 6,
        fitness = Fitness.EasyPace(600),
    )

    private fun planned(day: Int, miles: Double, week: Int = 1) = RunWorkout(
        LocalDate(2026, 12, day), week, RunType.EASY, listOf(RunBlock(listOf(RunStep(StepKind.RUN, miles = miles)))),
    )

    private fun done(day: Int, miles: Double) =
        RunActivity(LocalDateTime(2026, 12, day, 7, 0), "Run", miles, (miles * 600).toInt())

    @Test
    fun matchesTheLongestRunOfTheDay() {
        val run = planned(15, 5.0)
        val matches = matchRuns(listOf(run, planned(17, 4.0)), listOf(done(15, 0.8), done(15, 5.1)), easyPace = 600)
        assertEquals(mapOf(run to done(15, 5.1)), matches)
    }

    @Test
    fun aShortOutingDoesNotCountAsDone() {
        assertFalse(planned(15, 8.0).isDoneBy(done(15, 3.0), easyPace = 600))
        assertTrue(planned(15, 8.0).isDoneBy(done(15, 4.0), easyPace = 600))
    }

    @Test
    fun totalsTheMilesOfWeeksThatHaveStarted() {
        val plan = listOf(planned(15, 5.0), planned(22, 5.0, week = 2), planned(29, 5.0, week = 3))
        val runs = listOf(done(13, 9.0), done(15, 5.0), done(20, 6.0))
        val actual = actualWeeklyMiles(plan, runs, setup, today = LocalDate(2026, 12, 23))
        assertEquals(mapOf(1 to 11.0, 2 to 0.0), actual)
    }

    @Test
    fun hasNothingToCompareWithoutRunsInThePlan() {
        assertTrue(actualWeeklyMiles(listOf(planned(15, 5.0)), listOf(done(1, 5.0)), setup, monday).isEmpty())
    }
}
