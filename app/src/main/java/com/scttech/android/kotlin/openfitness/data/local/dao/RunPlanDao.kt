package com.scttech.android.kotlin.openfitness.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.scttech.android.kotlin.openfitness.data.local.entity.RunPlanEntity
import com.scttech.android.kotlin.openfitness.data.local.entity.RunWorkoutEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RunPlanDao {

    @Query("SELECT * FROM run_plans WHERE profileId = :profileId")
    fun observePlan(profileId: Long): Flow<RunPlanEntity?>

    @Query("SELECT * FROM run_workouts WHERE profileId = :profileId ORDER BY dateEpochDay")
    fun observeWorkouts(profileId: Long): Flow<List<RunWorkoutEntity>>

    @Query("SELECT * FROM run_workouts WHERE profileId = :profileId")
    suspend fun getWorkouts(profileId: Long): List<RunWorkoutEntity>

    @Insert
    suspend fun insertPlan(plan: RunPlanEntity)

    @Insert
    suspend fun insertWorkout(workout: RunWorkoutEntity)

    @Query("UPDATE run_workouts SET type = :type, blocksJson = :blocksJson WHERE profileId = :profileId AND eventId = :eventId")
    suspend fun updateWorkout(profileId: Long, eventId: Long, type: String, blocksJson: String)

    @Query("UPDATE run_workouts SET loggedRun = :loggedRun WHERE id = :id")
    suspend fun setLoggedRun(id: Long, loggedRun: String)

    /** Removes the plan and, by cascade, its workouts. */
    @Query("DELETE FROM run_plans WHERE profileId = :profileId")
    suspend fun deletePlan(profileId: Long)
}
