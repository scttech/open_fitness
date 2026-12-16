package com.scttech.android.kotlin.openfitness.domain.running

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RunDraftTest {

    @Test
    fun `easy running is one block at a wide pace`() {
        val step = RunDraft(miles = 4.0, paceSeconds = 600).blocks().single().steps.single()
        assertEquals(4.0, step.miles!!, 0.0)
        assertEquals(PaceRange(580, 620), step.pace)
    }

    @Test
    fun `intervals repeat between a warm up and cool down`() {
        val blocks = RunDraft(type = RunType.INTERVALS, reps = 5, repMiles = 0.25).blocks()
        assertEquals(listOf(1, 5, 1), blocks.map { it.times })
        assertEquals(0.25, blocks[1].steps.first().miles!!, 0.0)
        assertNull(blocks[1].steps.first().pace)
    }

    @Test
    fun `a warm up or cool down of nothing is left out`() {
        val blocks = RunDraft(type = RunType.TEMPO, warmUpMiles = 0.0, coolDownMiles = 0.0).blocks()
        assertEquals(StepKind.RUN, blocks.single().steps.single().kind)
    }

    @Test
    fun `every type builds steps with a positive length`() {
        for (type in RunDraft.TYPES) {
            val steps = RunDraft.of(type, null).blocks().flatMap { it.steps }
            assert(steps.all { (it.distanceMiles ?: it.seconds!!.toDouble()) > 0 }) { type }
        }
    }

    @Test
    fun `the 5K track session is twelve 400s then two 200s`() {
        val reps = RunDraft.of(RunType.TRACK_5K, null).blocks().filter { it.steps.size == 2 }
        assertEquals(listOf(12 to 400, 2 to 200), reps.map { it.times to it.steps.first().meters })
    }

    @Test
    fun `walking the recoveries changes only the recoveries`() {
        val steps = RunDraft(type = RunType.FARTLEK, walkRecoveries = true).blocks().flatMap { it.steps }
        assert(steps.all { (it.effort == Effort.WALK) == (it.kind == StepKind.RECOVER) })
    }

    @Test
    fun outAndBackReturnsTheSameDistanceFaster() {
        val (out, back) = RunDraft(type = RunType.OUT_AND_BACK, miles = 2.0, paceSeconds = 480).blocks().map { it.steps.single() }
        assertEquals(out.miles, back.miles)
        assertEquals(Effort.EASY, out.effort)
        assertEquals(PaceRange(475, 485), back.pace)
    }
}
