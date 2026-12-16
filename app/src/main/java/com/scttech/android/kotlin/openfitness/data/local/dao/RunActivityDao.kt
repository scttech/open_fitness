package com.scttech.android.kotlin.openfitness.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.scttech.android.kotlin.openfitness.data.local.entity.GarminRunEntity
import com.scttech.android.kotlin.openfitness.data.local.entity.RunActivityEntity
import kotlinx.coroutines.flow.Flow
import com.scttech.android.kotlin.openfitness.data.local.entity.GarminSkippedEntity

@Dao
interface RunActivityDao {

    @Query("SELECT * FROM run_activities WHERE profileId = :profileId ORDER BY startedAt")
    fun observe(profileId: Long): Flow<List<RunActivityEntity>>

    @Upsert
    suspend fun save(activities: List<RunActivityEntity>)

    @Query("SELECT * FROM garmin_runs WHERE profileId = :profileId")
    fun observeSynced(profileId: Long): Flow<List<GarminRunEntity>>

    /** Activities with nothing left to fetch: recent runs without laps are fetched again. */
    @Query(
        "SELECT garminId FROM garmin_runs WHERE profileId = :profileId AND (lapsJson IS NOT NULL OR startedAt < :lapsSince) " +
            "UNION SELECT garminId FROM garmin_skipped WHERE profileId = :profileId",
    )
    suspend fun settledIds(profileId: Long, lapsSince: String): List<Long>

    @Upsert
    suspend fun saveSkipped(skipped: GarminSkippedEntity)

    @Upsert
    suspend fun saveSynced(run: GarminRunEntity)
}
