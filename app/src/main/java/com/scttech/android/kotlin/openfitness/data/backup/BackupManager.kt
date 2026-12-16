package com.scttech.android.kotlin.openfitness.data.backup

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.Room
import androidx.room.withTransaction
import com.scttech.android.kotlin.openfitness.data.datastore.UserPreferencesDataSource
import com.scttech.android.kotlin.openfitness.data.garmin.GarminKeyStore
import com.scttech.android.kotlin.openfitness.data.garmin.GarminSync
import com.scttech.android.kotlin.openfitness.data.local.AvatarImageStore
import com.scttech.android.kotlin.openfitness.data.local.OpenFitnessDatabase
import com.scttech.android.kotlin.openfitness.data.local.migration.ALL_MIGRATIONS
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepository
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.di.IoDispatcher
import com.scttech.android.kotlin.openfitness.domain.backup.BackupManifest
import com.scttech.android.kotlin.openfitness.domain.backup.BackupSettings
import com.scttech.android.kotlin.openfitness.domain.model.AnimationSpeed
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import com.scttech.android.kotlin.openfitness.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import com.scttech.android.kotlin.openfitness.data.local.asDirectory
import com.scttech.android.kotlin.openfitness.data.local.deleteDatabaseOrLog
import com.scttech.android.kotlin.openfitness.data.local.deleteOrLog
import com.scttech.android.kotlin.openfitness.data.local.deleteTreeOrLog

private const val SNAPSHOT_NAME = "backup-snapshot.db"
private const val RESTORE_NAME = "restore.db"

enum class BackupProblem { NOT_A_BACKUP, NEWER_VERSION, SYNC_RUNNING, FAILED }

class BackupException(val problem: BackupProblem, cause: Throwable? = null) : Exception(problem.name, cause)

/** Writes everything the app holds, except Garmin keys, to one file, and puts such a file back. */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: OpenFitnessDatabase,
    private val preferences: UserPreferencesDataSource,
    private val avatarStore: AvatarImageStore,
    private val keys: GarminKeyStore,
    private val garminSync: GarminSync,
    private val workouts: WorkoutRepository,
    private val exercises: ExerciseRepository,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher,
) {
    private val restoreDirectory get() = File(context.cacheDir, "restore")

    /** @throws BackupException */
    suspend fun export(destination: Uri) = guarded {
        val snapshot = File(context.cacheDir, SNAPSHOT_NAME)
        snapshot.deleteOrLog()
        try {
            // A consistent copy, even while the app is writing.
            database.openHelper.writableDatabase.execSQL("VACUUM INTO ?", arrayOf(snapshot.absolutePath))
            val manifest = BackupManifest(
                createdAtEpochMillis = System.currentTimeMillis(),
                profileNames = database.profileDao().observeProfiles().first().map { it.name },
                settings = settings(),
            )
            val out = context.contentResolver.openOutputStream(destination, "wt") ?: throw IOException("Cannot open the file")
            BackupArchive.write(out, manifest, snapshot, avatarStore.files())
        } finally {
            snapshot.deleteOrLog()
        }
    }

    /**
     * Unpacks [source] ready for [restore], changing nothing yet.
     *
     * @throws BackupException if it is not a backup this version can read.
     */
    suspend fun open(source: Uri): BackupContents = guarded {
        val directory = restoreDirectory
        directory.deleteTreeOrLog()
        directory.asDirectory()
        val contents = context.contentResolver.openInputStream(source)?.use { BackupArchive.read(it, directory) }
            ?: throw BackupException(BackupProblem.NOT_A_BACKUP)
        val version = BackupArchive.databaseVersion(contents.database)?.takeIf { it > 0 }
            ?: throw BackupException(BackupProblem.NOT_A_BACKUP)
        if (version > database.openHelper.readableDatabase.version) throw BackupException(BackupProblem.NEWER_VERSION)
        contents
    }

    /**
     * Replaces everything with [contents]. The data is swapped in one transaction, so a failure
     * leaves what was there.
     *
     * @throws BackupException
     */
    suspend fun restore(contents: BackupContents) = guarded {
        // A sync writing runs while the profiles are swapped would file them under the wrong one.
        garminSync.whileNotSyncing {
            replaceData(contents)
            // Keys are filed by profile number, which may now belong to someone else.
            keys.clear()
        } ?: throw BackupException(BackupProblem.SYNC_RUNNING)
        applySettings(contents.manifest.settings)
        preferences.setCurrentProfileId(null)
        // An older backup lacks whatever has been added to the libraries since.
        workouts.seedTemplatesIfNeeded()
        exercises.seedExercisesIfNeeded()
        discard()
    }

    /** Removes what [open] unpacked. */
    fun discard() {
        context.deleteDatabaseOrLog(RESTORE_NAME)
        restoreDirectory.deleteTreeOrLog()
    }

    private suspend fun replaceData(contents: BackupContents) {
        context.deleteDatabaseOrLog(RESTORE_NAME)
        contents.database.copyTo(context.getDatabasePath(RESTORE_NAME).apply { parentFile?.asDirectory() })
        // Opening it through Room brings an older backup up to date and checks its tables.
        val staged = Room.databaseBuilder(context, OpenFitnessDatabase::class.java, RESTORE_NAME)
            .addMigrations(*ALL_MIGRATIONS)
            .build()
        try {
            val source = staged.openHelper.writableDatabase
            if (staged.profileDao().observeProfiles().first().isEmpty()) throw BackupException(BackupProblem.NOT_A_BACKUP)
            val photos = avatarStore.adopt(contents.avatars)
            staged.profileDao().observeProfiles().first().forEach { profile ->
                val photo = profile.avatarFilePath?.let { photos[File(it).name] }
                staged.profileDao().update(profile.copy(avatarFilePath = photo))
            }
            database.withTransaction { replaceAll(source, database.openHelper.writableDatabase) }
            avatarStore.keepOnly(photos.values)
        } finally {
            staged.close()
        }
    }

    private suspend fun settings() = BackupSettings(
        themeMode = preferences.themeMode.first().name,
        skinTone = preferences.skinTone.first().name,
        modelGender = preferences.modelGender.first().name,
        sessionAnimations = preferences.sessionAnimationsEnabled.first(),
        animationSpeed = preferences.animationSpeed.first().name,
    )

    private suspend fun applySettings(settings: BackupSettings) {
        ThemeMode.entries.named(settings.themeMode)?.let { preferences.setThemeMode(it) }
        SkinTone.entries.named(settings.skinTone)?.let { preferences.setSkinTone(it) }
        ModelGender.entries.named(settings.modelGender)?.let { preferences.setModelGender(it) }
        AnimationSpeed.entries.named(settings.animationSpeed)?.let { preferences.setAnimationSpeed(it) }
        preferences.setSessionAnimationsEnabled(settings.sessionAnimations)
    }

    private fun <T : Enum<T>> List<T>.named(name: String): T? = firstOrNull { it.name == name }

    /** Runs [work] off the main thread, reporting any failure as a [BackupException]. */
    private suspend fun <T> guarded(work: suspend () -> T): T = withContext(dispatcher) {
        try {
            work()
        } catch (e: IOException) {
            throw failed(e)
        } catch (e: SecurityException) {
            throw failed(e)
        } catch (e: IllegalStateException) {
            // Room's answer to a database whose tables are not what it expects.
            throw failed(e)
        } catch (e: android.database.SQLException) {
            throw failed(e)
        }
    }

    private fun failed(cause: Exception): BackupException {
        Log.w("BackupManager", "Backup failed", cause)
        return BackupException(BackupProblem.FAILED, cause)
    }
}
