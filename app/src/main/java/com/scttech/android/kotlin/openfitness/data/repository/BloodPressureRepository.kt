package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureEntry
import kotlinx.coroutines.flow.Flow

interface BloodPressureRepository {
    fun observeEntriesForProfile(profileId: Long): Flow<List<BloodPressureEntry>>
    suspend fun addEntry(entry: BloodPressureEntry): Long
    suspend fun deleteEntry(entry: BloodPressureEntry)
}
