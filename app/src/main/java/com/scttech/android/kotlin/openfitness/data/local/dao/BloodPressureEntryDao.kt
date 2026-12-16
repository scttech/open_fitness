package com.scttech.android.kotlin.openfitness.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.scttech.android.kotlin.openfitness.data.local.entity.BloodPressureEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BloodPressureEntryDao {

    @Query("SELECT * FROM blood_pressure_entries WHERE profileId = :profileId ORDER BY dateEpochDay ASC, id ASC")
    fun observeEntriesForProfile(profileId: Long): Flow<List<BloodPressureEntryEntity>>

    @Insert
    suspend fun insert(entry: BloodPressureEntryEntity): Long

    @Delete
    suspend fun delete(entry: BloodPressureEntryEntity)
}
