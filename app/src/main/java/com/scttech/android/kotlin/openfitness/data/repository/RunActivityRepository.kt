package com.scttech.android.kotlin.openfitness.data.repository

import android.net.Uri
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface RunActivityRepository {
    fun observe(profileId: Long): Flow<List<RunActivity>>

    /** Imports the runs in a Garmin Connect CSV export; returns how many it held, or null if unreadable. */
    suspend fun importGarminCsv(profileId: Long, file: Uri): Int?

    /** The Garmin activity ids with nothing left to fetch. Runs since [lapsSince] synced without laps are not among them. */
    suspend fun settledIds(profileId: Long, lapsSince: LocalDate): Set<Long>

    /** Remembers an activity that is not a run. */
    suspend fun skipSynced(profileId: Long, garminId: Long)

    suspend fun saveSynced(profileId: Long, garminId: Long, run: RunActivity)
}
