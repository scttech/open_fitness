package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.data.local.dao.RunTemplateDao
import com.scttech.android.kotlin.openfitness.data.local.entity.RunTemplateEntity
import com.scttech.android.kotlin.openfitness.data.local.entityJson
import com.scttech.android.kotlin.openfitness.domain.running.RunDraft
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RunTemplateRepositoryImpl @Inject constructor(
    private val dao: RunTemplateDao,
) : RunTemplateRepository {

    override fun observe(profileId: Long): Flow<List<RunTemplate>> =
        dao.observe(profileId).map { list -> list.map { it.toDomain() } }

    override suspend fun get(id: Long): RunTemplate? = dao.get(id)?.toDomain()

    override suspend fun save(template: RunTemplate) {
        val json = entityJson.encodeToString(RunDraft.serializer(), template.draft)
        dao.save(RunTemplateEntity(template.id, template.profileId, template.name, json, template.onWatch))
    }

    override suspend fun setOnWatch(id: Long, onWatch: Boolean) = dao.setOnWatch(id, onWatch)

    override suspend fun delete(id: Long) = dao.delete(id)

    private fun RunTemplateEntity.toDomain() =
        RunTemplate(id, profileId, name, entityJson.decodeFromString(RunDraft.serializer(), draftJson), onWatch)
}
