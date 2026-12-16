package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import kotlinx.coroutines.flow.Flow

data class RunTemplate(
    val id: Long,
    val profileId: Long,
    val name: String,
    val draft: RunDraft,
    val onWatch: Boolean = false,
)

interface RunTemplateRepository {
    fun observe(profileId: Long): Flow<List<RunTemplate>>
    suspend fun get(id: Long): RunTemplate?

    /** Adds [template], or updates it when its id is already saved. */
    suspend fun save(template: RunTemplate)
    suspend fun setOnWatch(id: Long, onWatch: Boolean)
    suspend fun delete(id: Long)
}
