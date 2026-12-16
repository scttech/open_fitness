package com.scttech.android.kotlin.openfitness.data.backup

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** A new table has to be added to [BACKUP_TABLES], or backups would leave it out without a word. */
class BackupTablesTest {

    private val entities: List<JsonElement> = File("schemas/com.scttech.android.kotlin.openfitness.data.local.OpenFitnessDatabase")
        .listFiles().orEmpty()
        .maxBy { it.nameWithoutExtension.toInt() }
        .let { Json.parseToJsonElement(it.readText()).jsonObject.getValue("database").jsonObject.getValue("entities").jsonArray }

    private fun JsonElement.text(key: String) = jsonObject.getValue(key).jsonPrimitive.content

    @Test
    fun everyTableIsBackedUp() {
        assertEquals(entities.map { it.text("tableName") }.sorted(), BACKUP_TABLES.sorted())
    }

    @Test
    fun everyTableComesAfterThoseItRefersTo() {
        entities.forEach { entity ->
            val table = entity.text("tableName")
            entity.jsonObject["foreignKeys"]?.jsonArray.orEmpty().forEach { key ->
                val parent = key.text("table")
                assertTrue("$parent must come before $table", BACKUP_TABLES.indexOf(parent) < BACKUP_TABLES.indexOf(table))
            }
        }
    }
}
