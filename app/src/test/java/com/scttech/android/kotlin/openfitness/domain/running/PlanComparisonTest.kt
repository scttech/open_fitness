package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanComparisonTest {

    private val easy = PaceRange(570, 630)
    private val tempo = PaceRange(480, 500)

    private fun workout(vararg steps: RunStep) =
        RunWorkout(LocalDate(2026, 12, 15), 1, RunType.TEMPO, listOf(RunBlock(steps.toList())))

    private fun run(secondsPerMile: Int) =
        RunActivity(LocalDateTime(2026, 12, 15, 7, 0), "Run", 4.0, 4 * secondsPerMile)

    @Test
    fun averagesTheWholeRunWarmUpIncluded() {
        val planned = workout(RunStep(StepKind.WARMUP, miles = 2.0), RunStep(StepKind.RUN, miles = 2.0, pace = tempo))
        assertEquals(PaceRange(525, 565), planned.plannedAveragePace(easy))
    }

    @Test
    fun saysWhetherThePaceWasMet() {
        val planned = workout(RunStep(StepKind.RUN, miles = 4.0, pace = tempo))
        fun verdict(pace: Int) = compareRuns(mapOf(planned to run(pace)), easy).single().paceVerdict
        assertEquals(Verdict.UNDER, verdict(460))
        assertEquals(Verdict.ON_TARGET, verdict(508))
        assertEquals(Verdict.OVER, verdict(520))
    }

    @Test
    fun hasNoPaceForARunMostlyByFeel() {
        val hills = workout(RunStep(StepKind.RUN, miles = 1.0), RunStep(StepKind.HILL, seconds = 600, effort = Effort.HARD))
        assertNull(hills.plannedAveragePace(easy))
    }

    @Test
    fun hasNoPaceForARunHeldToHeartRate() {
        val planned = workout(RunStep(StepKind.RUN, miles = 4.0, pace = easy, heartRate = HeartRange(120, 140), heartRateTarget = true))
        assertNull(planned.plannedAveragePace(easy))
        assertEquals(HeartRange(120, 140), planned.plannedHeartRate(600))
    }
}
