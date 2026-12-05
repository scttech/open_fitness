package com.scttech.android.kotlin.openfitness.domain.model

/** How fast the exercise animations play; slower speeds make the form easier to follow. */
enum class AnimationSpeed(val multiplier: Float, val label: String) {
    HALF(0.5f, "0.5×"),
    THREE_QUARTERS(0.75f, "0.75×"),
    NORMAL(1f, "1×"),
    FAST(1.5f, "1.5×"),
    ;

    /** The speed a tap on the speed chip moves to, wrapping from the fastest back to the slowest. */
    fun next(): AnimationSpeed = entries[(ordinal + 1) % entries.size]
}
