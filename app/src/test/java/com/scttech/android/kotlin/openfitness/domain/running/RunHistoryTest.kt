package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunHistoryTest {

    private val today = LocalDate(2026, 12, 16)

    private fun run(month: Int, day: Int, miles: Double, seconds: Int, title: String = "Run") =
        RunActivity(LocalDateTime(2026, month, day, 8, 0), title, miles, seconds)

    @Test
    fun `suggests answers from recent runs and the latest race`() {
        val runs = listOf(run(12, 12, 3.11, 1517, "5K Race"), run(12, 6, 6.0, 3700), run(11, 29, 5.0, 3000), run(12, 2, 2.0, 1200))
        val suggestion = RunHistory.suggest(runs, today)!!
        assertEquals(2, suggestion.weeklyMiles)
        assertEquals(6, suggestion.longestRunMiles)
        assertEquals(3, suggestion.availableDays.size)
        // The 6 and 5 mile runs were Sundays.
        assertEquals(6, suggestion.longRunDay)
        assertEquals(Fitness.Race(RaceDistance.FIVE_K, 1517), suggestion.race)
    }

    @Test
    fun `no recent runs, no suggestion`() {
        assertNull(RunHistory.suggest(listOf(run(1, 1, 3.0, 1800)), today))
    }

    @Test
    fun `stats keep the fastest run of each distance`() {
        val stats = RunHistory.stats(listOf(run(12, 12, 3.11, 1517), run(12, 1, 3.12, 1600), run(12, 2, 4.0, 2000)), today)
        assertEquals(1517, stats.bests.values.single().seconds)
        assertEquals(12, stats.weeks.size)
    }

    @Test
    fun `run walk covers about the same distance and leaves speed work alone`() {
        val easy = RunWorkout(today, 1, RunType.EASY, listOf(RunBlock(listOf(RunStep(StepKind.RUN, miles = 4.0, pace = PaceRange(590, 610))))))
        val split = RunWalk(120, 60).apply(easy)
        assertEquals(4.0, split.estimatedMiles(600), 0.25)
        assertTrue(split.blocks.single().times > 5)
        val tempo = easy.copy(type = RunType.TEMPO)
        assertEquals(tempo, RunWalk(120, 60).apply(tempo))
    }
}
