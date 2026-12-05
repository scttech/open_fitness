package com.scttech.android.kotlin.openfitness.data.repository

import android.net.Uri
import com.scttech.android.kotlin.openfitness.domain.model.AnimationSpeed
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import com.scttech.android.kotlin.openfitness.domain.model.ThemeMode
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    fun observeProfiles(): Flow<List<Profile>>
    fun observeProfile(id: Long): Flow<Profile?>
    /** The active profile itself, tracking [currentProfileId] - null while none is selected. */
    fun observeCurrentProfile(): Flow<Profile?>
    val currentProfileId: Flow<Long?>
    suspend fun setCurrentProfile(profileId: Long?)
    /** App-wide light/dark preference, independent of which profile is active. */
    val themeMode: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)
    /** App-wide skin tone of the animated figure, independent of which profile is active. */
    val skinTone: Flow<SkinTone>
    suspend fun setSkinTone(tone: SkinTone)
    /** App-wide choice of which body demonstrates the exercises, independent of which profile is active. */
    val modelGender: Flow<ModelGender>
    suspend fun setModelGender(gender: ModelGender)
    /** App-wide: whether live sessions show the exercise animation. The exercise detail screen always does. */
    val sessionAnimationsEnabled: Flow<Boolean>
    suspend fun setSessionAnimationsEnabled(enabled: Boolean)
    /** App-wide playback speed of the exercise animations, everywhere they appear. */
    val animationSpeed: Flow<AnimationSpeed>
    suspend fun setAnimationSpeed(speed: AnimationSpeed)
    suspend fun createProfile(name: String, colorIndex: Int): Long
    suspend fun renameProfile(profile: Profile, newName: String)
    suspend fun deleteProfile(profile: Profile)
    /** The active profile's [WeightUnit] - [WeightUnit.KG] while no profile is selected. */
    val weightUnit: Flow<WeightUnit>
    suspend fun setWeightUnit(profileId: Long, unit: WeightUnit)
    /** Sessions per week to aim for; null turns the goal off. Clamped to 1..14. */
    suspend fun setWeeklySessionGoal(profileId: Long, goal: Int?)
    suspend fun setTimerSoundEnabled(profileId: Long, enabled: Boolean)
    /** Which kinds of spoken cue the profile's timers give; an empty set keeps them silent. */
    suspend fun setSpeechCues(profileId: Long, cues: Set<SpeechCue>)
    /** How many seconds before a countdown ends the tick sounds begin. */
    suspend fun setTimerCountdownSeconds(profileId: Long, seconds: Int)
    suspend fun setTimerWorkColor(profileId: Long, argb: Int)
    suspend fun setTimerRestColor(profileId: Long, argb: Int)
    suspend fun updateAvatarFromUri(profile: Profile, uri: Uri)
    suspend fun updateAvatarPreset(profile: Profile, presetKey: String)
    /** Not suspend - just creates an empty local file + FileProvider Uri, needed synchronously to launch the camera intent. */
    fun createAvatarCaptureUri(): Uri
}
