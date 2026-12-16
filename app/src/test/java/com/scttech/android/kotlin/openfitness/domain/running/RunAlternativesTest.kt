package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RunAlternativesTest {

    private val start = LocalDate(2027, 1, 4)
    private val setup = RunSetup(
        raceDate = start.plus(18 * 7 - 1, DateTimeUnit.DAY),
        startDate = start,
        weeklyMiles = 20,
        longestRunMiles = 8,
        daysPerWeek = 4,
        longRunDay = 6,
        fitness = Fitness.Race(RaceDistance.TEN_K, 55 * 60),
    )
    private val paces = setup.paces()
    private val plan = (RunningPlanGenerator.generate(setup) as PlanResult.Success).workouts

    private fun RunWorkout.miles() = estimatedMiles(paces.easy.middle)

    @Test
    fun `every editable run of a plan has an alternative of about its length`() {
        plan.filter { it.isEditable }.forEach { run ->
            val alternatives = alternativesFor(run, setup, paces)
            assertTrue("${run.type} has none", alternatives.isNotEmpty() || run.type == RunType.LONG)
            alternatives.filter { it.reason != SwapReason.EASIER }.forEach {
                val off = it.run.miles() - run.miles()
                assertTrue("${it.run.type} for ${run.type} is $off miles out", off in -2.5..2.5)
                assertEquals(run.date, it.run.date)
            }
        }
    }

    @Test
    fun `races and time trials are not swapped`() {
        plan.filter { !it.isEditable }.forEach { assertTrue(alternativesFor(it, setup, paces).isEmpty()) }
    }

    @Test
    fun `no hills for a runner without them`() {
        val flat = setup.copy(includeHills = false)
        val offered = plan.filter { it.isEditable }.flatMap { alternativesFor(it, flat, paces) }

        assertFalse(offered.any { it.reason == SwapReason.ON_HILLS })
    }

    @Test
    fun `a changed run can go back to what the plan had`() {
        val planned = plan.first { it.type == RunType.EASY }
        val changed = planned.copy(type = RunType.RECOVERY, blocks = RunDraft.of(RunType.RECOVERY, paces).blocks())

        val first = alternativesFor(changed, setup, paces).first()

        assertEquals(SwapReason.AS_PLANNED, first.reason)
        assertEquals(planned.blocks, first.run.blocks)
    }
}
