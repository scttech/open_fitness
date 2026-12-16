package com.scttech.android.kotlin.openfitness.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.scttech.android.kotlin.openfitness.data.local.entity.RunTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RunTemplateDao {

    @Query("SELECT * FROM run_templates WHERE profileId = :profileId ORDER BY id")
    fun observe(profileId: Long): Flow<List<RunTemplateEntity>>

    @Query("SELECT * FROM run_templates WHERE id = :id")
    suspend fun get(id: Long): RunTemplateEntity?

    @Query("UPDATE run_templates SET onWatch = :onWatch WHERE id = :id")
    suspend fun setOnWatch(id: Long, onWatch: Boolean)

    @Upsert
    suspend fun save(template: RunTemplateEntity)

    @Query("DELETE FROM run_templates WHERE id = :id")
    suspend fun delete(id: Long)
}
