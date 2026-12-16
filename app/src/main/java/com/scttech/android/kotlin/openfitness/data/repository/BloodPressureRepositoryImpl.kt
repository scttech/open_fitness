package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.data.local.dao.BloodPressureEntryDao
import com.scttech.android.kotlin.openfitness.data.local.entity.asDomainModel
import com.scttech.android.kotlin.openfitness.data.local.entity.asEntity
import com.scttech.android.kotlin.openfitness.domain.model.BloodPressureEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BloodPressureRepositoryImpl @Inject constructor(
    private val bloodPressureEntryDao: BloodPressureEntryDao,
) : BloodPressureRepository {

    override fun observeEntriesForProfile(profileId: Long): Flow<List<BloodPressureEntry>> =
        bloodPressureEntryDao.observeEntriesForProfile(profileId).map { entities -> entities.map { it.asDomainModel() } }

    override suspend fun addEntry(entry: BloodPressureEntry): Long = bloodPressureEntryDao.insert(entry.asEntity())

    override suspend fun deleteEntry(entry: BloodPressureEntry) {
        bloodPressureEntryDao.delete(entry.asEntity())
    }
}
