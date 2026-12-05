package com.scttech.android.kotlin.openfitness.domain.model

/** The supported training protocols. Each has a distinct [WorkoutStyleConfig] shape. */
enum class WorkoutStyle {
    TABATA,
    GREASE_THE_GROOVE,
    PYRAMID,
    DENSITY,
    STEP_LOADING,
    EMOM,
    FOLLOW_ALONG,
}
