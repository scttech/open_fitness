package com.scttech.android.kotlin.openfitness.domain.model

import kotlinx.datetime.Instant

enum class ExerciseCategory {
    CHEST,
    BACK,
    SHOULDERS,
    ARMS,
    LEGS,
    CORE,
    FULL_BODY,
    CARDIO,
    MOBILITY,
    MARTIAL_ARTS,
}

enum class ExerciseEquipment {
    BODYWEIGHT,
    BARBELL,
    DUMBBELL,
    KETTLEBELL,
    MACE,
    MACHINE,
    BAND,
    GRAPPLING_DUMMY,
    CARDIO_MACHINE,
    OTHER,
}

/**
 * A reference-library movement. Global (no [Profile]) and shared across profiles - workouts and
 * programs link to one by [id] but always keep a denormalized copy of the name, so nothing breaks
 * if the linked exercise is later renamed or deleted.
 */
data class Exercise(
    val id: Long = 0L,
    val name: String,
    val category: ExerciseCategory,
    val equipment: ExerciseEquipment,
    val formNotes: String = "",
    val isCustom: Boolean = false,
    /** Name of the clip in the bundled 3D animation library that demonstrates this movement, or null if there is none. */
    val animationName: String? = null,
    val createdAt: Instant,
)
