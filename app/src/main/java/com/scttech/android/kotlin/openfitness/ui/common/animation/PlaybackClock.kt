package com.scttech.android.kotlin.openfitness.ui.common.animation

/**
 * Playback position in clip seconds, as opposed to wall-clock seconds: it runs at [speed] times real time and
 * stands still while paused. Changing speed or pausing keeps the current position, so the figure never jumps.
 * [nanoTime] is injectable for tests.
 */
internal class PlaybackClock(private val nanoTime: () -> Long = System::nanoTime) {
    private var anchorNanos = nanoTime()
    private var anchorSeconds = 0f

    var paused = false
        private set

    var speed = 1f
        set(value) {
            rebase()
            field = value
        }

    /** Seconds into the clip, before looping. */
    val seconds: Float
        get() = if (paused) anchorSeconds else anchorSeconds + (nanoTime() - anchorNanos) / 1e9f * speed

    /** Back to the clip's start, keeping the pause state and speed. */
    fun restart() {
        anchorNanos = nanoTime()
        anchorSeconds = 0f
    }

    fun togglePaused() {
        rebase()
        paused = !paused
    }

    private fun rebase() {
        anchorSeconds = seconds
        anchorNanos = nanoTime()
    }
}
