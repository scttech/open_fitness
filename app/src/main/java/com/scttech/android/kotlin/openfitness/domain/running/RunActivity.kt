package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDateTime

/** A run that was actually done, as imported from Garmin Connect. */
data class RunActivity(
    val startedAt: LocalDateTime,
    val title: String,
    val miles: Double,
    val seconds: Int,
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
)
