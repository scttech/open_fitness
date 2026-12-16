package com.scttech.android.kotlin.openfitness.data.repository

import android.content.Context
import android.net.Uri
import com.scttech.android.kotlin.openfitness.data.local.dao.RunActivityDao
import com.scttech.android.kotlin.openfitness.data.local.entity.RunActivityEntity
import com.scttech.android.kotlin.openfitness.domain.garmin.GarminCsvParser
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RunActivityRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: RunActivityDao,
) : RunActivityRepository {

    override fun observe(profileId: Long): Flow<List<RunActivity>> = dao.observe(profileId).map { list ->
        list.map {
            RunActivity(
                LocalDateTime.parse(it.startedAt), it.title, it.miles, it.seconds, it.avgHeartRate, it.maxHeartRate,
            )
        }
    }

    override suspend fun importGarminCsv(profileId: Long, file: Uri): Int? {
        val text = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(file)?.bufferedReader()?.use { it.readText() }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
        } ?: return null
        val runs = withContext(Dispatchers.Default) { GarminCsvParser.parse(text) }
        if (runs.isEmpty()) return null
        dao.save(
            runs.map {
                RunActivityEntity(
                    profileId, it.startedAt.toString(), it.title, it.miles, it.seconds, it.avgHeartRate, it.maxHeartRate,
                )
            },
        )
        return runs.size
    }
}
