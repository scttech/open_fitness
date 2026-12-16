package com.scttech.android.kotlin.openfitness.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureEntry
import kotlinx.datetime.LocalDate

@Entity(
    tableName = "blood_pressure_entries",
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
data class BloodPressureEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val profileId: Long,
    val dateEpochDay: Long,
    val systolic: Int,
    val diastolic: Int,
    val pulse: Int?,
    val note: String,
)

fun BloodPressureEntryEntity.asDomainModel() = BloodPressureEntry(
    id = id,
    profileId = profileId,
    date = LocalDate.fromEpochDays(dateEpochDay.toInt()),
    systolic = systolic,
    diastolic = diastolic,
    pulse = pulse,
    note = note,
)

fun BloodPressureEntry.asEntity() = BloodPressureEntryEntity(
    id = id,
    profileId = profileId,
    dateEpochDay = date.toEpochDays().toLong(),
    systolic = systolic,
    diastolic = diastolic,
    pulse = pulse,
    note = note,
)
