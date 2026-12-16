package com.scttech.android.kotlin.openfitness.domain.running

import kotlinx.datetime.LocalDateTime

/** A run that was actually done, from Garmin Connect. */
data class RunActivity(
    val startedAt: LocalDateTime,
    val title: String,
    val miles: Double,
    val seconds: Int,
    val avgHeartRate: Int? = null,
    val maxHeartRate: Int? = null,
    /** The fastest stretch of each distance inside the run, in seconds; empty without its track. */
    val efforts: Map<RecordDistance, Int> = emptyMap(),
    /** The watch's laps; empty for a run imported from a file. */
    val laps: List<RunLap> = emptyList(),
)
