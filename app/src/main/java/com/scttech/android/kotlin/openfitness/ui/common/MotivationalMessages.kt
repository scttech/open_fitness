package com.scttech.android.kotlin.openfitness.ui.common

import com.scttech.android.kotlin.openfitness.R

/** Shown once a session (program or workout) is completed, to send the user off on a high note. */
object MotivationalMessages {
    private val messages = listOf(
        R.string.motivational_1,
        R.string.motivational_2,
        R.string.motivational_3,
        R.string.motivational_4,
        R.string.motivational_5,
        R.string.motivational_6,
        R.string.motivational_7,
        R.string.motivational_8,
    )

    fun random(): UiText = UiText.Resource(messages.random())
}
