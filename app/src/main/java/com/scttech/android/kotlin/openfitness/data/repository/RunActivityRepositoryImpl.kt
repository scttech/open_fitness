package com.scttech.android.kotlin.openfitness.data.repository

import android.content.Context
import android.net.Uri
import com.scttech.android.kotlin.openfitness.data.local.dao.RunActivityDao
import com.scttech.android.kotlin.openfitness.data.local.entity.GarminRunEntity
import com.scttech.android.kotlin.openfitness.data.local.entity.RunActivityEntity
import com.scttech.android.kotlin.openfitness.domain.garmin.GarminCsvParser
import com.scttech.android.kotlin.openfitness.domain.running.RecordDistance
import com.scttech.android.kotlin.openfitness.domain.running.RunActivity
import com.scttech.android.kotlin.openfitness.domain.running.sameRun
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDateTime
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import com.scttech.android.kotlin.openfitness.data.local.entity.GarminSkippedEntity
import com.scttech.android.kotlin.openfitness.data.local.entityJson
import com.scttech.android.kotlin.openfitness.domain.running.RunLap
import kotlinx.datetime.LocalDate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.coroutines.CoroutineDispatcher
import com.scttech.android.kotlin.openfitness.di.DefaultDispatcher
import com.scttech.android.kotlin.openfitness.di.IoDispatcher

@Singleton
class RunActivityRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dao: RunActivityDao,
    @param:IoDispatcher private val io: CoroutineDispatcher,
    @param:DefaultDispatcher private val computation: CoroutineDispatcher,
) : RunActivityRepository {

    override fun observe(profileId: Long): Flow<List<RunActivity>> =
        combine(dao.observe(profileId), dao.observeSynced(profileId)) { activities, synced ->
            val tracked = synced.associateBy { it.startedAt }
            activities.map {
                val run = tracked[it.startedAt]
                it.toDomain().copy(efforts = run?.efforts().orEmpty(), laps = run?.laps().orEmpty())
            }
        }

    override suspend fun settledIds(profileId: Long, lapsSince: LocalDate): Set<Long> =
        dao.settledIds(profileId, lapsSince.toString()).toSet()

    override suspend fun skipSynced(profileId: Long, garminId: Long) =
        dao.saveSkipped(GarminSkippedEntity(profileId, garminId))

    override suspend fun saveSynced(profileId: Long, garminId: Long, run: RunActivity) {
        // A run already imported from a file keeps its start time, so it is not counted twice.
        val startedAt = sameRun(held(profileId), run)?.startedAt ?: run.startedAt
        dao.save(listOf(run.copy(startedAt = startedAt).toEntity(profileId)))
        dao.saveSynced(
            GarminRunEntity(
                profileId, garminId, startedAt.toString(),
                mileSeconds = run.efforts[RecordDistance.MILE],
                fiveKSeconds = run.efforts[RecordDistance.FIVE_K],
                tenKSeconds = run.efforts[RecordDistance.TEN_K],
                halfSeconds = run.efforts[RecordDistance.HALF_MARATHON],
                marathonSeconds = run.efforts[RecordDistance.MARATHON],
                lapsJson = entityJson.encodeToString(lapList, run.laps),
            ),
        )
    }

    override suspend fun importGarminCsv(profileId: Long, file: Uri): Int? {
        val text = withContext(io) {
            try {
                context.contentResolver.openInputStream(file)?.bufferedReader()?.use { it.readText() }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null
            }
        } ?: return null
        val runs = withContext(computation) { GarminCsvParser.parse(text) }
        if (runs.isEmpty()) return null
        val held = held(profileId)
        dao.save(runs.map { run -> run.copy(startedAt = sameRun(held, run)?.startedAt ?: run.startedAt).toEntity(profileId) })
        return runs.size
    }

    private val lapList = ListSerializer(RunLap.serializer())

    private fun GarminRunEntity.laps(): List<RunLap> =
        lapsJson?.let { entityJson.decodeFromString(lapList, it) }.orEmpty()

    private suspend fun held(profileId: Long): List<RunActivity> = dao.observe(profileId).first().map { it.toDomain() }

    private fun RunActivityEntity.toDomain() =
        RunActivity(LocalDateTime.parse(startedAt), title, miles, seconds, avgHeartRate, maxHeartRate)

    private fun RunActivity.toEntity(profileId: Long) =
        RunActivityEntity(profileId, startedAt.toString(), title, miles, seconds, avgHeartRate, maxHeartRate)

    private fun GarminRunEntity.efforts(): Map<RecordDistance, Int> = listOfNotNull(
        mileSeconds?.let { RecordDistance.MILE to it },
        fiveKSeconds?.let { RecordDistance.FIVE_K to it },
        tenKSeconds?.let { RecordDistance.TEN_K to it },
        halfSeconds?.let { RecordDistance.HALF_MARATHON to it },
        marathonSeconds?.let { RecordDistance.MARATHON to it },
    ).toMap()
}
