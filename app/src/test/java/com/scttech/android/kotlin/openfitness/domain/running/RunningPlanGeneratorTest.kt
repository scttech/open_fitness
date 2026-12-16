package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunningPlanGeneratorTest {

    private val start = LocalDate(2027, 1, 4) // Monday
    private fun setup(
        weeks: Int = 18,
        weekly: Int = 20,
        longest: Int = 8,
        days: Int = 4,
        longRunDay: Int = 6,
        goal: Int? = null,
        distance: RaceDistance = RaceDistance.MARATHON,
    ) = RunSetup(
        raceDate = start.plus(weeks * 7 - 1, DateTimeUnit.DAY),
        startDate = start,
        weeklyMiles = weekly,
        longestRunMiles = longest,
        daysPerWeek = days,
        longRunDay = longRunDay,
        fitness = Fitness.Race(RaceDistance.TEN_K, 55 * 60),
        goalSeconds = goal,
        goalDistance = distance,
    )

    private fun plan(setup: RunSetup) = RunningPlanGenerator.generate(setup) as PlanResult.Success

    private fun List<RunWorkout>.longRuns() =
        filter { it.type.isLong }
            .map { workout -> workout.blocks.sumOf { block -> block.times * block.steps.sumOf { it.miles ?: 0.0 } } }

    @Test
    fun `plan runs from the start date to the race`() {
        val setup = setup()
        val result = plan(setup)
        assertEquals(18, result.weeks)
        assertEquals(setup.raceDate, result.workouts.last().date)
        assertEquals(RunType.RACE, result.workouts.last().type)
        assertTrue(result.workouts.all { it.date >= start })
    }

    @Test
    fun `every full week has the requested days with the long run on the chosen day`() {
        for (days in 3..6) {
            val result = plan(setup(days = days, longRunDay = 5))
            result.workouts.filter { it.week < result.weeks }.groupBy { it.week }.values.forEach { week ->
                assertEquals(days, week.map { it.date }.distinct().size)
                val long = week.single { it.type.isLong }
                assertEquals(DayOfWeek.SATURDAY, long.date.dayOfWeek)
            }
        }
    }

    @Test
    fun `long run builds to twenty miles in small steps and then tapers`() {
        val long = plan(setup()).workouts.longRuns()
        assertEquals(20.0, long.max(), 0.01)
        var best = long.first()
        long.forEach {
            assertTrue("$it after $best", it <= best + 2.0)
            best = maxOf(best, it)
        }
        val taper = long.takeLast(2)
        assertTrue(taper[0] < 14 && taper[1] <= 10)
    }

    @Test
    fun `fourth week steps back`() {
        val long = plan(setup()).workouts.longRuns()
        assertTrue(long[3] < long[2])
        assertTrue(long[4] > long[3])
    }

    @Test
    fun `too little time is refused`() {
        assertEquals(PlanResult.TooShort(8), RunningPlanGenerator.generate(setup(weeks = 7)))
    }

    @Test
    fun `a distant race starts the plan later`() {
        val result = plan(setup(weeks = 40))
        assertEquals(24, result.weeks)
        assertTrue(result.workouts.first().date > start.plus(15, DateTimeUnit.WEEK))
    }

    @Test
    fun `warns about a low base and an ambitious goal`() {
        val warnings = plan(setup(weekly = 8, longest = 3, weeks = 10, goal = 3 * 3600)).warnings
        assertTrue(warnings.containsAll(PlanWarning.entries - PlanWarning.BACK_TO_BACK))
    }

    @Test
    fun `paces get slower as the effort gets easier`() {
        val paces = plan(setup()).paces
        assertTrue(paces.interval.middle < paces.tempo.middle)
        assertTrue(paces.tempo.middle < paces.race.middle)
        assertTrue(paces.race.middle < paces.easy.middle)
        // A 55:00 10K predicts a marathon a little over four hours.
        assertEquals(4 * 3600 + 13 * 60.0, paces.predictedRaceSeconds.toDouble(), 120.0)
    }

    @Test
    fun `every distance builds a plan that ends with its race`() {
        val peaks = RaceDistance.entries.map { distance ->
            for (days in 3..6) {
                for (weeks in listOf(8, 12, 30)) {
                    val result = plan(setup(weeks = weeks, days = days, longest = 4, distance = distance))
                    val race = result.workouts.last()
                    assertEquals(RunType.RACE, race.type)
                    assertEquals(distance.miles, race.estimatedMiles(600), 0.01)
                }
            }
            plan(setup(longest = 4, distance = distance)).peakLongRunMiles
        }
        assertEquals(listOf(6.0, 8.0, 13.0, 20.0), peaks)
    }

    @Test
    fun `short races train race pace in repeats and skip fast finish long runs`() {
        val workouts = plan(setup(weeks = 10, distance = RaceDistance.FIVE_K)).workouts
        assertTrue(workouts.none { it.type == RunType.LONG_FAST_FINISH || it.type == RunType.LONG_RACE_PACE })
        assertTrue(workouts.any { run -> run.type == RunType.RACE_PACE && run.blocks.any { it.times > 1 } })
    }

    @Test
    fun `race pace and prediction follow the goal distance`() {
        val tenK = plan(setup(distance = RaceDistance.TEN_K)).paces
        assertEquals(55 * 60.0, tenK.predictedRaceSeconds.toDouble(), 5.0)
        val half = plan(setup(distance = RaceDistance.HALF_MARATHON, goal = 2 * 3600)).paces
        assertEquals((2 * 3600 / RaceDistance.HALF_MARATHON.miles), half.race.middle.toDouble(), 1.0)
    }

    @Test
    fun `without a race date the plan finishes with a goal run on the long run day`() {
        val end = RunningPlanGenerator.endDate(start.plus(2, DateTimeUnit.DAY), weeks = 10, longRunDay = 5)
        assertEquals(DayOfWeek.SATURDAY, end.dayOfWeek)
        val result = plan(setup(distance = RaceDistance.HALF_MARATHON).copy(raceDate = end, hasRaceDate = false))
        assertEquals(10, result.weeks)
        assertEquals(end, result.workouts.last().date)
        assertEquals(RunType.GOAL_RUN, result.workouts.last().type)
    }

    @Test
    fun `a marathon plan uses every kind of run`() {
        val types = plan(setup(days = 5)).workouts.map { it.type }.toSet()
        val expected = RunType.entries - setOf(RunType.GOAL_RUN, RunType.STRENGTH, RunType.MOBILITY) -
            // Offered as single workouts only, or in shorter-distance plans.
            setOf(RunType.STRIDES, RunType.HILL_SPRINTS, RunType.LADDER, RunType.TRACK_5K, RunType.FOUR_TWO_FOUR, RunType.BURSTS, RunType.OUT_AND_BACK)
        assertEquals(expected.toSet(), types)
    }

    @Test
    fun `time trials fall in every other lighter week, from the first`() {
        val trials = plan(setup()).workouts.filter { it.type == RunType.TIME_TRIAL }.map { it.week }
        assertEquals(listOf(4, 12), trials)
    }

    @Test
    fun `no part of a long run has a negative length`() {
        for (distance in RaceDistance.entries) {
            for (longest in 0..24) {
                val miles = plan(setup(longest = longest, distance = distance)).workouts
                    .flatMap { it.blocks }.flatMap { it.steps }.mapNotNull { it.miles }
                assertTrue(miles.all { it > 0 })
            }
        }
    }

    @Test
    fun `strength and mobility go on rest days apart from each other`() {
        for (days in 3..6) {
            val setup = setup(days = days).copy(strengthWorkoutId = 1, strengthPerWeek = 2, mobilityWorkoutId = 2)
            val week = plan(setup).workouts.filter { it.week == 2 }
            val strength = week.filter { it.type == RunType.STRENGTH }.map { it.date }
            assertEquals(2, strength.distinct().size)
            assertTrue(week.single { it.type == RunType.MOBILITY }.date !in strength)
            if (days <= 4) {
                val runDates = week.filter { it.type < RunType.STRENGTH }.map { it.date }
                assertTrue(strength.none { it in runDates })
            }
        }
        assertTrue(plan(setup()).workouts.none { it.type == RunType.STRENGTH || it.type == RunType.MOBILITY })
    }

    private fun weekTwo(available: Set<Int>, runs: Int, long: Int = 6) =
        plan(setup(days = runs, longRunDay = long).copy(availableDays = available)).workouts.filter { it.week == 2 }

    @Test
    fun `runs only fall on available days, for any choice of days`() {
        for (mask in 0 until 128) {
            val available = (0..6).filter { mask and (1 shl it) != 0 }.toSet()
            for (runs in 3..minOf(6, available.size)) {
                for (long in available) {
                    val week = weekTwo(available, runs, long)
                    val days = week.map { it.date.dayOfWeek.ordinal }
                    assertEquals(runs, days.distinct().size)
                    assertTrue(available.containsAll(days))
                    assertEquals(long, week.single { it.type.isLong }.date.dayOfWeek.ordinal)
                }
            }
        }
    }

    @Test
    fun `the harder workout keeps away from the long run when the days allow`() {
        // Monday, Friday, Saturday and a Sunday long run: Friday is the only day not touching Sunday.
        val week = weekTwo(setOf(0, 4, 5, 6), runs = 3)
        val quality = week.single { it.type == RunType.FARTLEK || it.type == RunType.HILLS }
        assertEquals(DayOfWeek.FRIDAY, quality.date.dayOfWeek)
    }

    @Test
    fun `warns when the harder workout has to sit next to the long run`() {
        val result = plan(setup(days = 3).copy(availableDays = setOf(0, 5, 6)))
        assertTrue(PlanWarning.BACK_TO_BACK in result.warnings)
    }

    @Test
    fun `every day free gives the same layout as before days were asked`() {
        for (runs in 3..5) {
            val before = plan(setup(days = runs)).workouts.map { it.date }
            val after = plan(setup(days = runs).copy(availableDays = (0..6).toSet())).workouts.map { it.date }
            assertEquals(before, after)
        }
    }

    @Test
    fun `without hills, fartlek takes the place of hill repeats`() {
        val hilly = plan(setup()).workouts
        val flat = plan(setup().copy(includeHills = false)).workouts
        assertTrue(hilly.any { it.type == RunType.HILLS })
        assertTrue(flat.none { it.type == RunType.HILLS })
        assertEquals(
            hilly.map { it.date to if (it.type == RunType.HILLS) RunType.FARTLEK else it.type },
            flat.map { it.date to it.type },
        )
    }
}
