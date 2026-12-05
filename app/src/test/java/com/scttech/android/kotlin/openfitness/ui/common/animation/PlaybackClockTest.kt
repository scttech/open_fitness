package com.scttech.android.kotlin.openfitness.ui.common.animation

import com.scttech.android.kotlin.openfitness.domain.model.AnimationSpeed
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackClockTest {
    private var now = 0L
    private val clock = PlaybackClock { now }

    private fun advance(seconds: Float) {
        now += (seconds * 1e9f).toLong()
    }

    @Test
    fun runsAtRealTimeByDefault() {
        advance(2f)
        assertEquals(2f, clock.seconds, 1e-4f)
    }

    @Test
    fun speedScalesOnlyTheTimeAfterTheChange() {
        advance(2f)
        clock.speed = 0.5f
        assertEquals(2f, clock.seconds, 1e-4f) // no jump at the change
        advance(2f)
        assertEquals(3f, clock.seconds, 1e-4f)
        clock.speed = 1.5f
        advance(2f)
        assertEquals(6f, clock.seconds, 1e-4f)
    }

    @Test
    fun pauseHoldsThePositionAndResumesFromIt() {
        advance(1f)
        clock.togglePaused()
        advance(5f)
        assertEquals(1f, clock.seconds, 1e-4f)
        clock.speed = 0.5f // changing speed while paused does not move it either
        assertEquals(1f, clock.seconds, 1e-4f)
        clock.togglePaused()
        advance(2f)
        assertEquals(2f, clock.seconds, 1e-4f)
    }

    @Test
    fun restartGoesBackToTheStartAndKeepsTheSpeed() {
        clock.speed = 0.5f
        advance(4f)
        clock.restart()
        advance(2f)
        assertEquals(1f, clock.seconds, 1e-4f)
    }

    @Test
    fun speedChipCyclesSlowestToFastestAndWraps() {
        assertEquals(
            listOf(AnimationSpeed.THREE_QUARTERS, AnimationSpeed.NORMAL, AnimationSpeed.FAST, AnimationSpeed.HALF),
            generateSequence(AnimationSpeed.HALF) { it.next() }.drop(1).take(4).toList(),
        )
    }
}
