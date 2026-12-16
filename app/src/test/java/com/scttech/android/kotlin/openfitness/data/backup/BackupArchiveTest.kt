package com.scttech.android.kotlin.openfitness.data.backup

import com.scttech.android.kotlin.openfitness.domain.backup.BACKUP_FORMAT
import com.scttech.android.kotlin.openfitness.domain.backup.BackupManifest
import com.scttech.android.kotlin.openfitness.domain.backup.BackupSettings
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class BackupArchiveTest {

    @get:Rule val folder = TemporaryFolder()

    private val manifest = BackupManifest(
        createdAtEpochMillis = 1_000L,
        profileNames = listOf("Sam"),
        settings = BackupSettings("DARK", "ORIGINAL", "FEMALE", sessionAnimations = false, animationSpeed = "NORMAL"),
    )

    private fun write(manifest: BackupManifest = this.manifest): ByteArray {
        val database = folder.newFile().apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val avatar = folder.newFile("avatar_1_5.jpg").apply { writeBytes(byteArrayOf(4, 5)) }
        return ByteArrayOutputStream().also { BackupArchive.write(it, manifest, database, listOf(avatar)) }.toByteArray()
    }

    private fun read(bytes: ByteArray, into: File = folder.newFolder()) = BackupArchive.read(bytes.inputStream(), into)

    private fun zip(vararg entries: Pair<String, String>): ByteArray = ByteArrayOutputStream().also { out ->
        ZipOutputStream(out).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.encodeToByteArray())
                zip.closeEntry()
            }
        }
    }.toByteArray()

    @Test
    fun whatIsWrittenIsReadBack() {
        val contents = requireNotNull(read(write()))

        assertEquals(manifest, contents.manifest)
        assertArrayEquals(byteArrayOf(1, 2, 3), contents.database.readBytes())
        assertEquals(listOf("avatar_1_5.jpg"), contents.avatars.map { it.name })
        assertArrayEquals(byteArrayOf(4, 5), contents.avatars.single().readBytes())
    }

    @Test
    fun theFileSaysWhichFormatItIs() {
        val written = ZipInputStream(write().inputStream()).use { zip ->
            zip.nextEntry
            zip.readBytes().decodeToString()
        }

        assertTrue(written.contains("\"format\":$BACKUP_FORMAT"))
    }

    @Test
    fun otherFilesAreRefused() {
        assertNull(read("not a zip".encodeToByteArray()))
        assertNull(read(zip("readme.txt" to "hello")))
        assertNull(read(zip("manifest.json" to "{ nonsense", "database.db" to "x")))
    }

    @Test
    fun aLaterFormatIsRefused() {
        assertNull(read(write(manifest.copy(format = BACKUP_FORMAT + 1))))
    }

    @Test
    fun anEntryCannotWriteOutsideTheFolder() {
        val into = folder.newFolder("in")
        read(zip("avatars/../escaped" to "x", "avatars/database.db" to "x"), into)

        assertFalse(File(folder.root, "escaped").exists())
        assertEquals(emptyList<String>(), into.list().orEmpty().toList())
    }

    @Test
    fun theSchemaVersionIsReadFromAnSqliteHeader() {
        val header = ByteArray(100)
        "SQLite format 3\u0000".encodeToByteArray().copyInto(header)
        header[63] = 22

        assertEquals(22, BackupArchive.databaseVersion(folder.newFile().apply { writeBytes(header) }))
        assertNull(BackupArchive.databaseVersion(folder.newFile().apply { writeText("something else") }))
    }
}
