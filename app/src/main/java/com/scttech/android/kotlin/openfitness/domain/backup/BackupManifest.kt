package com.scttech.android.kotlin.openfitness.domain.backup

import kotlinx.serialization.Serializable

/** The layout of a backup file. Raise it only if an older app could no longer read the file. */
const val BACKUP_FORMAT = 1

/** What a backup file says about itself, plus the app-wide settings kept outside the database. */
@Serializable
data class BackupManifest(
    val format: Int = BACKUP_FORMAT,
    val createdAtEpochMillis: Long,
    val profileNames: List<String>,
    val settings: BackupSettings,
)

/** Settings by enum name, so one this version doesn't know is simply left as it is. */
@Serializable
data class BackupSettings(
    val themeMode: String,
    val skinTone: String,
    val modelGender: String,
    val sessionAnimations: Boolean,
    val animationSpeed: String,
)
