package com.scttech.android.kotlin.openfitness.data.backup

import com.scttech.android.kotlin.openfitness.domain.backup.BACKUP_FORMAT
import com.scttech.android.kotlin.openfitness.domain.backup.BackupManifest
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val MANIFEST = "manifest.json"
private const val DATABASE = "database.db"
private const val AVATARS = "avatars/"

private val SQLITE_MAGIC = "SQLite format 3\u0000".encodeToByteArray()
private const val SQLITE_HEADER_BYTES = 100
private const val USER_VERSION_OFFSET = 60

/** The unpacked parts of a backup file. */
class BackupContents(val manifest: BackupManifest, val database: File, val avatars: List<File>)

/** A backup file is a zip of a manifest, a copy of the database and the profile photos. */
object BackupArchive {

    // The format number is a default value, and has to be in the file.
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun write(out: OutputStream, manifest: BackupManifest, database: File, avatars: List<File>) {
        ZipOutputStream(out).use { zip ->
            zip.entry(MANIFEST) { it.write(json.encodeToString(manifest).encodeToByteArray()) }
            zip.entry(DATABASE) { database.inputStream().use { input -> input.copyTo(it) } }
            avatars.forEach { avatar ->
                zip.entry(AVATARS + avatar.name) { avatar.inputStream().use { input -> input.copyTo(it) } }
            }
        }
    }

    /** Unpacks [input] into the empty [directory]. Null if it is not a backup file. */
    fun read(input: InputStream, directory: File): BackupContents? = try {
        unpack(input, directory)
    } catch (_: IOException) {
        null
    } catch (_: IllegalArgumentException) {
        // A damaged manifest or entry name.
        null
    }

    /** The schema version in an SQLite file's header, or null if it is not an SQLite file. */
    fun databaseVersion(file: File): Int? {
        val header = ByteArray(SQLITE_HEADER_BYTES)
        val read = file.inputStream().use { it.readNBytes(header, 0, header.size) }
        val isDatabase = read == header.size && header.copyOf(SQLITE_MAGIC.size).contentEquals(SQLITE_MAGIC)
        return if (isDatabase) ByteBuffer.wrap(header).getInt(USER_VERSION_OFFSET) else null
    }

    private fun unpack(input: InputStream, directory: File): BackupContents? {
        var manifest: BackupManifest? = null
        var database: File? = null
        val avatars = mutableListOf<File>()
        ZipInputStream(input).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                when {
                    entry.name == MANIFEST -> manifest = json.decodeFromString<BackupManifest>(zip.readBytes().decodeToString())
                    entry.name == DATABASE -> database = zip.saveTo(File(directory, DATABASE))
                    entry.name.startsWith(AVATARS) -> avatarName(entry.name)?.let { avatars += zip.saveTo(File(directory, it)) }
                }
            }
        }
        val found = manifest?.takeIf { it.format <= BACKUP_FORMAT } ?: return null
        return database?.let { BackupContents(found, it, avatars) }
    }

    /** A plain file name, so that an entry cannot write outside the folder. */
    private fun avatarName(entryName: String): String? = entryName.removePrefix(AVATARS)
        .takeIf { it.isNotEmpty() && File(it).name == it && !it.startsWith('.') && it != DATABASE }

    private fun InputStream.saveTo(file: File): File {
        file.outputStream().use { copyTo(it) }
        return file
    }

    private inline fun ZipOutputStream.entry(name: String, write: (OutputStream) -> Unit) {
        putNextEntry(ZipEntry(name))
        write(this)
        closeEntry()
    }
}
