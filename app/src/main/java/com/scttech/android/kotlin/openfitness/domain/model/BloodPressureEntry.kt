package com.scttech.android.kotlin.openfitness.domain.model

import kotlinx.datetime.LocalDate

/** A single blood-pressure reading (mmHg) for a profile. Pulse (beats per minute) is optional. */
data class BloodPressureEntry(
    val id: Long = 0L,
    val profileId: Long,
    val date: LocalDate,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int? = null,
    val note: String = "",
) {
    val category: BloodPressureCategory get() = BloodPressureCategory.of(systolic, diastolic)
}

/** Adult ranges from the American Heart Association. Informational only, not medical advice. */
enum class BloodPressureCategory {
    NORMAL,
    ELEVATED,
    STAGE_1,
    STAGE_2,
    CRISIS,
    ;

    companion object {
        fun of(systolic: Int, diastolic: Int): BloodPressureCategory = when {
            systolic > 180 || diastolic > 120 -> CRISIS
            systolic >= 140 || diastolic >= 90 -> STAGE_2
            systolic >= 130 || diastolic >= 80 -> STAGE_1
            systolic >= 120 -> ELEVATED
            else -> NORMAL
        }
    }
}
