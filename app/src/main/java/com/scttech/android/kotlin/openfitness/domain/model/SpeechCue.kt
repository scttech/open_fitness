package com.scttech.android.kotlin.openfitness.domain.model

/** A kind of spoken timer cue. Each profile turns on the kinds it wants; none are on to begin with. */
enum class SpeechCue {
    /** The exercise's name as a work interval starts. */
    EXERCISE,

    /** A rest starting, with what comes next, and "Next set" when a rest between sets ends. */
    REST,

    /** Encouragement at the midpoint of a work interval. */
    HALFWAY,

    /** Encouragement just before the countdown beeps of a long work interval. */
    ALMOST_THERE,

    /** "Workout complete" when the last interval ends. */
    WORKOUT_COMPLETE,
    ;

    companion object {
        /** Reads cues stored by [toStorage]; names it doesn't recognize are dropped. */
        fun fromStorage(value: String): Set<SpeechCue> =
            value.split(',').mapNotNull { name -> entries.firstOrNull { it.name == name } }.toSet()

        fun toStorage(cues: Set<SpeechCue>): String = cues.sortedBy { it.ordinal }.joinToString(",") { it.name }
    }
}
