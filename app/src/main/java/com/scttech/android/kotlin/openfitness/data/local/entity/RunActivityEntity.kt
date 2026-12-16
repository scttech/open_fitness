package com.scttech.android.kotlin.openfitness.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/** An imported run. The start time identifies it, so importing the same export again changes nothing. */
@Entity(
    tableName = "run_activities",
    primaryKeys = ["profileId", "startedAt"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RunActivityEntity(
    val profileId: Long,
    /** ISO local date and time. */
    val startedAt: String,
    val title: String,
    val miles: Double,
    val seconds: Int,
    val avgHeartRate: Int?,
    val maxHeartRate: Int?,
)
