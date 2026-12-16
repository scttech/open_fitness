package com.scttech.android.kotlin.openfitness.data.repository

import android.net.Uri
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import kotlinx.coroutines.flow.Flow

interface RunActivityRepository {
    fun observe(profileId: Long): Flow<List<RunActivity>>

    /** Imports the runs in a Garmin Connect CSV export; returns how many it held, or null if unreadable. */
    suspend fun importGarminCsv(profileId: Long, file: Uri): Int?
}
