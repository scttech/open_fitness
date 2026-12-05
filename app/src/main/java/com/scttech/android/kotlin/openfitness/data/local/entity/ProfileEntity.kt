package com.scttech.android.kotlin.openfitness.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.scttech.android.kotlin.openfitness.domain.model.DEFAULT_TIMER_COUNTDOWN_SECONDS
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import kotlinx.datetime.Instant

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorIndex: Int,
    val createdAtEpochMillis: Long,
    val timerSoundEnabled: Boolean = true,
    val speechCuesEnabled: Boolean = false,
    val timerCountdownSeconds: Int = DEFAULT_TIMER_COUNTDOWN_SECONDS,
    val timerWorkColorArgb: Int? = null,
    val timerRestColorArgb: Int? = null,
    val avatarPresetKey: String? = null,
    val avatarFilePath: String? = null,
    val weightUnit: String = "KG",
    val weeklySessionGoal: Int? = null,
)

fun ProfileEntity.asDomainModel() = Profile(
    id = id,
    name = name,
    colorIndex = colorIndex,
    createdAt = Instant.fromEpochMilliseconds(createdAtEpochMillis),
    timerSoundEnabled = timerSoundEnabled,
    speechCuesEnabled = speechCuesEnabled,
    timerCountdownSeconds = timerCountdownSeconds,
    timerWorkColorArgb = timerWorkColorArgb,
    timerRestColorArgb = timerRestColorArgb,
    avatarPresetKey = avatarPresetKey,
    avatarFilePath = avatarFilePath,
    weightUnit = WeightUnit.fromName(weightUnit),
    weeklySessionGoal = weeklySessionGoal,
)

fun Profile.asEntity() = ProfileEntity(
    id = id,
    name = name,
    colorIndex = colorIndex,
    createdAtEpochMillis = createdAt.toEpochMilliseconds(),
    timerSoundEnabled = timerSoundEnabled,
    speechCuesEnabled = speechCuesEnabled,
    timerCountdownSeconds = timerCountdownSeconds,
    timerWorkColorArgb = timerWorkColorArgb,
    timerRestColorArgb = timerRestColorArgb,
    avatarPresetKey = avatarPresetKey,
    avatarFilePath = avatarFilePath,
    weightUnit = weightUnit.name,
    weeklySessionGoal = weeklySessionGoal,
)
