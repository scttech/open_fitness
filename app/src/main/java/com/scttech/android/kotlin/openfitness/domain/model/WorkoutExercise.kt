package com.scttech.android.kotlin.openfitness.domain.model

import kotlinx.serialization.Serializable

/**
 * A single planned movement within a workout. Which of the optional target fields matter is
 * determined by the workout's [WorkoutStyleConfig] - e.g. a Tabata circuit exercise mostly cares
 * about [order] and [name] (the timer drives sets/duration), while a Step-Loading exercise cares
 * about [targetWeightKg] and [targetReps].
 */
@Serializable
data class WorkoutExercise(
    val order: Int,
    val name: String,
    /** Links into the [Exercise] library when picked from it; `name` stays the display source of truth. */
    val exerciseId: Long? = null,
    val targetSets: Int? = null,
    val targetReps: Int? = null,
    val targetWeightKg: Double? = null,
    val targetDurationSeconds: Int? = null,
    val targetDistanceMeters: Double? = null,
    val notes: String? = null,
    /** True for a rest step in a Follow Along sequence - [name]/[exerciseId] are ignored, [targetDurationSeconds] is the rest length. */
    val isRest: Boolean = false,
) {
    companion object {
        /** The [name] stored for rest steps. Screens show their own translated label for rest instead of this. */
        const val REST_STEP_NAME = "Rest"
    }
}
