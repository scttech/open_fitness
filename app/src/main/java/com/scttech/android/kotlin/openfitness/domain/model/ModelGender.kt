package com.scttech.android.kotlin.openfitness.domain.model

/**
 * Which body demonstrates the exercises. Both models ride on the same skeleton and carry the same clips
 * and props, so every exercise plays on either.
 */
enum class ModelGender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
}
