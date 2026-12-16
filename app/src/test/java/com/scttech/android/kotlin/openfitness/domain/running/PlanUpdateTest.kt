package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PlanUpdateTest {

    private val start = LocalDate(2027, 1, 4)
    private val old = RunSetup(
        raceDate = start.plus(18 * 7 - 1, DateTimeUnit.DAY),
        startDate = start,
        weeklyMiles = 20,
        longestRunMiles = 8,
        daysPerWeek = 4,
        longRunDay = 6,
        fitness = Fitness.Race(RaceDistance.TEN_K, 60 * 60),
    )
    private val quicker = old.copy(fitness = Fitness.Race(RaceDistance.TEN_K, 50 * 60))

    private fun plan(setup: RunSetup) = (RunningPlanGenerator.generate(setup) as PlanResult.Success).workouts

    private val saved = plan(old)
    private val target = saved.first { it.type == RunType.EASY }

    private fun updated(edit: RunWorkout) =
        keepingEdits(old, saved.map { if (it.date == edit.date) edit else it }, quicker, plan(quicker))

    private fun List<RunWorkout>.on(run: RunWorkout) = single { it.date == run.date && it.isEditable }

    private fun RunWorkout.firstPace() = blocks.flatMap { it.steps }.firstNotNullOfOrNull { it.pace }

    private fun RunWorkout.with(miles: Double, pace: PaceRange?) =
        copy(blocks = listOf(RunBlock(listOf(RunStep(StepKind.RUN, miles = miles, pace = pace)))))

    @Test
    fun `without edits the new plan is used as it is`() {
        assertEquals(plan(quicker), keepingEdits(old, saved, quicker, plan(quicker)))
    }

    @Test
    fun `an edited run keeps its distance and takes the new paces`() {
        val run = updated(target.with(7.5, old.paces().easy)).on(target)

        assertEquals(7.5, run.estimatedMiles(600), 0.01)
        assertEquals(quicker.paces().easy, run.firstPace())
    }

    @Test
    fun `a pace the runner chose stays`() {
        val chosen = PaceRange(801, 811)

        assertEquals(chosen, updated(target.with(4.0, chosen)).on(target).firstPace())
    }

    @Test
    fun `a single pace from the run builder moves with the plan`() {
        val middle = old.paces().tempo.middle
        val run = updated(target.with(4.0, PaceRange(middle - 5, middle + 5))).on(target)

        assertEquals(quicker.paces().tempo.middle, run.firstPace()?.middle)
        assertNotEquals(middle, run.firstPace()?.middle)
    }
}
