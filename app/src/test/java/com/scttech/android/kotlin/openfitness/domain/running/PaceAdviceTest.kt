package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaceAdviceTest {

    private val start = LocalDate(2027, 1, 4)
    private val setup = RunSetup(
        raceDate = start.plus(18 * 7 - 1, DateTimeUnit.DAY),
        startDate = start,
        weeklyMiles = 20,
        longestRunMiles = 8,
        daysPerWeek = 4,
        longRunDay = 6,
        fitness = Fitness.Race(RaceDistance.TEN_K, 60 * 60),
    )
    private val tempo = setup.paces().tempo
    private val today = start.plus(60, DateTimeUnit.DAY)

    /** A four mile tempo run on each of the first days, and the runs done at [paces]. */
    private fun advice(vararg paces: Int, plan: RunSetup = setup): PaceAdvice? {
        val planned = paces.indices.map { day ->
            val step = RunStep(StepKind.RUN, miles = 4.0, pace = tempo)
            RunWorkout(start.plus(day, DateTimeUnit.DAY), 1, RunType.TEMPO, listOf(RunBlock(listOf(step))))
        }
        val done = paces.mapIndexed { day, pace ->
            RunActivity(start.plus(day, DateTimeUnit.DAY).atTime(8, 0), "Run", 4.0, pace * 4)
        }
        return paceAdvice(plan, planned, done, today)
    }

    private fun quickened(advice: PaceAdvice?) = setup.copy(fitness = advice!!.fitness).paces().tempo.middle - tempo.middle

    @Test
    fun `two of the last three hard runs off the same way change the paces a little`() {
        val faster = advice(tempo.middle - 40, tempo.middle, tempo.middle - 40)
        assertTrue((faster as PaceAdvice.OffTarget).faster)
        assertTrue(quickened(faster) in -16..-12)

        val slower = advice(tempo.middle + 40, tempo.middle + 40, tempo.middle)
        assertEquals(false, (slower as PaceAdvice.OffTarget).faster)
        assertTrue(quickened(slower) in 12..16)
    }

    @Test
    fun `one bad day, or runs that disagree, change nothing`() {
        assertNull(advice(tempo.middle, tempo.middle, tempo.middle + 40))
        assertNull(advice(tempo.middle - 40, tempo.middle + 40, tempo.middle + 40))
    }

    @Test
    fun `runs from before the paces were confirmed are not looked at`() {
        val confirmed = setup.copy(fitnessDate = start.plus(5, DateTimeUnit.DAY))

        assertNull(advice(tempo.middle + 40, tempo.middle + 40, plan = confirmed))
    }

    @Test
    fun `a time trial is read from the fastest stretch inside the run`() {
        val trial = RunWorkout(start, 1, RunType.TIME_TRIAL, listOf(RunBlock(listOf(RunStep(StepKind.RUN, miles = 8.0)))))
        val run = RunActivity(
            LocalDateTime(2027, 1, 4, 8, 0), "Trial", 8.7, 5200,
            efforts = mapOf(RecordDistance.TEN_K to 3300),
        )

        val advice = paceAdvice(setup, listOf(trial), listOf(run), today)

        assertEquals(FitnessEvidence(RaceDistance.TEN_K, 3300, start), (advice as PaceAdvice.TrialRun).effort)
    }
}
