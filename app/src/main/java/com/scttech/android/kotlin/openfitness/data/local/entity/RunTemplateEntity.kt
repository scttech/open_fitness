package com.scttech.android.kotlin.openfitness.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A running workout the user built, kept to be scheduled whenever they like. */
@Entity(
    tableName = "run_templates",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId")],
)
data class RunTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    /** Blank when the user did not name it. */
    val name: String,
    val draftJson: String,
    /** Whether every watch sync takes this workout along. */
    @ColumnInfo(defaultValue = "0") val onWatch: Boolean = false,
)
