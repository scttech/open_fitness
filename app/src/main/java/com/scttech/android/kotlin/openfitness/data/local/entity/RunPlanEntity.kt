package com.scttech.android.kotlin.openfitness.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A profile's running plan (at most one), kept as the setup answers that produced it. */
@Entity(
    tableName = "run_plans",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class RunPlanEntity(
    @PrimaryKey val profileId: Long,
    val setupJson: String,
)

/** One run of a plan; [eventId] is its entry on the calendar. */
@Entity(
    tableName = "run_workouts",
    foreignKeys = [
        ForeignKey(
            entity = RunPlanEntity::class,
            parentColumns = ["profileId"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId")],
)
data class RunWorkoutEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val eventId: Long,
    val dateEpochDay: Long,
    val week: Int,
    val type: String,
    val blocksJson: String,
    /** The start time of the activity that last ticked this run off. */
    val loggedRun: String? = null,
)
