package com.scttech.android.kotlin.openfitness.data.garmin

import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Looks for new runs for every profile that is due, without being asked. */
@Singleton
class GarminAutoSync @Inject constructor(
    private val profiles: ProfileRepository,
    private val sync: GarminSync,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    suspend fun run() {
        profiles.observeProfiles().first().forEach { sync.syncNewest(it.id) }
    }

    fun runInBackground() {
        scope.launch { run() }
    }
}
