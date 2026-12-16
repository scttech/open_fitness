package com.scttech.android.kotlin.openfitness.data.garmin

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

/** Keeps runs up to date while the app is closed. Scheduled by the application class. */
@HiltWorker
class GarminSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val autoSync: GarminAutoSync,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        autoSync.run()
        return Result.success()
    }
}
