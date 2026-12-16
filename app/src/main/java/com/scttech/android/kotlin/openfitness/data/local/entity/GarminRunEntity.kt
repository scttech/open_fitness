package com.scttech.android.kotlin.openfitness.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey

/**
 * A run fetched by Garmin sync: which activity it was, and the fastest stretches found in its track.
 * Kept apart from [RunActivityEntity] so that importing a file over the same run leaves these alone.
 */
@Entity(
    tableName = "garmin_runs",
    primaryKeys = ["profileId", "garminId"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class GarminRunEntity(
    val profileId: Long,
    val garminId: Long,
    /** Matches [RunActivityEntity.startedAt]. */
    val startedAt: String,
    val mileSeconds: Int?,
    val fiveKSeconds: Int?,
    val tenKSeconds: Int?,
    val halfSeconds: Int?,
    val marathonSeconds: Int?,
    /** Null for a run synced before laps were kept. */
    val lapsJson: String? = null,
)

/** An activity Garmin lists with the runs that turned out not to be one, so it is not fetched again. */
@Entity(
    tableName = "garmin_skipped",
    primaryKeys = ["profileId", "garminId"],
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class GarminSkippedEntity(val profileId: Long, val garminId: Long)
