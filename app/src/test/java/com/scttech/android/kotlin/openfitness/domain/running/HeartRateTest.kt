package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeartRateTest {

    private val paces = TrainingPaces.from(Fitness.EasyPace(600), null, RaceDistance.MARATHON)
    private val today = LocalDate(2026, 12, 16)

    private fun workout(type: RunType, pace: PaceRange) =
        RunWorkout(today, 1, type, listOf(RunBlock(listOf(RunStep(StepKind.RUN, miles = 3.0, pace = pace)))))

    private fun RunWorkout.step() = blocks.single().steps.single()

    @Test
    fun `easy running gets the range and speed work does not`() {
        val easy = HeartRate.apply(workout(RunType.EASY, paces.easy), 200, paces, asTarget = true)
        assertEquals(HeartRange(130, 150), easy.step().heartRate)
        assertNull(HeartRate.apply(workout(RunType.TEMPO, paces.tempo), 200, paces, true).step().heartRate)
        assertNull(HeartRate.apply(workout(RunType.LONG, paces.race), 200, paces, true).step().heartRate)
    }

    @Test
    fun `the maximum passes over the two highest readings`() {
        val runs = listOf(215, 195, 189, 188).mapIndexed { index, max ->
            RunActivity(LocalDateTime(2026, 12, index + 1, 8, 0), "Run", 3.0, 1800, 150, max)
        }
        assertEquals(189, RunHistory.maxHeartRate(runs, today))
        assertNull(RunHistory.maxHeartRate(runs.take(2), today))
    }

    @Test
    fun `a draft targets heart rate only on its easy part`() {
        val draft = RunDraft(type = RunType.LONG_FAST_FINISH, miles = 8.0, heartRate = HeartRange(120, 140))
        assertEquals(listOf(true, false), draft.blocks().map { it.steps.single().heartRateTarget })
    }
}
