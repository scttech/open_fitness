package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LapsTest {

    private val fast = PaceRange(420, 440)

    /** A mile to warm up, two quarter miles hard with a jog between, and a mile to cool down. */
    private val intervals = RunWorkout(
        LocalDate(2026, 12, 15), 1, RunType.INTERVALS,
        listOf(
            RunBlock(listOf(RunStep(StepKind.WARMUP, miles = 1.0))),
            RunBlock(listOf(RunStep(StepKind.RUN, miles = 0.25, pace = fast), RunStep(StepKind.RECOVER, seconds = 90)), times = 2),
            RunBlock(listOf(RunStep(StepKind.COOLDOWN, miles = 1.0))),
        ),
    )

    private fun lap(kind: LapKind, miles: Double, seconds: Int) = RunLap(kind, seconds, miles * 1609.344)

    private val followed = listOf(
        lap(LapKind.WARMUP, 1.0, 600),
        lap(LapKind.ACTIVE, 0.25, 108),
        lap(LapKind.RECOVERY, 0.12, 90),
        lap(LapKind.ACTIVE, 0.25, 130),
        lap(LapKind.RECOVERY, 0.12, 90),
        lap(LapKind.COOLDOWN, 1.0, 600),
    )

    @Test
    fun judgesEachRepOnItsOwn() {
        val reps = intervals.alignLaps(followed)!!.filter { it.rep != null }
        assertEquals(listOf(1, 2), reps.map { it.rep })
        assertEquals(listOf(Verdict.ON_TARGET, Verdict.OVER), reps.map { it.verdict })
    }

    @Test
    fun comparesTheFastPartsWithoutWarmUpAndCoolDown() {
        val run = RunActivity(LocalDateTime(2026, 12, 15, 7, 0), "Run", 2.74, 1618, laps = followed)
        val comparison = compareRuns(mapOf(intervals to run), PaceRange(570, 630)).single()
        assertEquals(476, comparison.actualPace)
        assertEquals(fast, comparison.targetPace)
    }

    @Test
    fun picksOutRepsWhenTheLapsAreLabelledButNotOnePerStep() {
        // The last recovery was skipped.
        val laps = followed.filterIndexed { index, _ -> index != 4 }
        assertEquals(2, intervals.alignLaps(laps)!!.count { it.rep != null })
    }

    @Test
    fun leavesMileSplitsAlone() {
        assertNull(intervals.alignLaps(List(3) { lap(LapKind.ACTIVE, 1.0, 560) }))
    }
}
