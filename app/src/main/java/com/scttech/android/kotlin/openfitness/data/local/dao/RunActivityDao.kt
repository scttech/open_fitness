package com.scttech.android.kotlin.openfitness.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.scttech.android.kotlin.openfitness.data.local.entity.RunActivityEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RunActivityDao {

    @Query("SELECT * FROM run_activities WHERE profileId = :profileId ORDER BY startedAt")
    fun observe(profileId: Long): Flow<List<RunActivityEntity>>

    @Upsert
    suspend fun save(activities: List<RunActivityEntity>)
}
