package com.scttech.android.kotlin.openfitness.data.repository

import com.scttech.android.kotlin.openfitness.data.garmin.GarminKeyStore
import android.net.Uri
import com.scttech.android.kotlin.openfitness.data.datastore.UserPreferencesDataSource
import com.scttech.android.kotlin.openfitness.data.local.AvatarImageStore
import com.scttech.android.kotlin.openfitness.data.local.dao.ProfileDao
import com.scttech.android.kotlin.openfitness.data.local.entity.asDomainModel
import com.scttech.android.kotlin.openfitness.data.local.entity.asEntity
import com.scttech.android.kotlin.openfitness.domain.model.MAX_TIMER_COUNTDOWN_SECONDS
import com.scttech.android.kotlin.openfitness.domain.model.MIN_TIMER_COUNTDOWN_SECONDS
import com.scttech.android.kotlin.openfitness.domain.model.MAX_WEEKLY_SESSION_GOAL
import com.scttech.android.kotlin.openfitness.domain.model.MIN_WEEKLY_SESSION_GOAL
import com.scttech.android.kotlin.openfitness.domain.model.AnimationSpeed
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import com.scttech.android.kotlin.openfitness.domain.model.ThemeMode
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import javax.inject.Inject
import javax.inject.Singleton

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val profileDao: ProfileDao,
    private val preferencesDataSource: UserPreferencesDataSource,
    private val garminKeyStore: GarminKeyStore,
    private val avatarImageStore: AvatarImageStore,
) : ProfileRepository {

    override fun observeProfiles(): Flow<List<Profile>> =
        profileDao.observeProfiles().map { entities -> entities.map { it.asDomainModel() } }

    override fun observeProfile(id: Long): Flow<Profile?> =
        profileDao.observeProfile(id).map { it?.asDomainModel() }

    override fun observeCurrentProfile(): Flow<Profile?> =
        currentProfileId.flatMapLatest { id -> if (id == null) flowOf(null) else observeProfile(id) }

    override val currentProfileId: Flow<Long?> = preferencesDataSource.currentProfileId

    override suspend fun setCurrentProfile(profileId: Long?) {
        preferencesDataSource.setCurrentProfileId(profileId)
    }

    override val themeMode: Flow<ThemeMode> = preferencesDataSource.themeMode

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferencesDataSource.setThemeMode(mode)
    }

    override val skinTone: Flow<SkinTone> = preferencesDataSource.skinTone

    override suspend fun setSkinTone(tone: SkinTone) {
        preferencesDataSource.setSkinTone(tone)
    }

    override val modelGender: Flow<ModelGender> = preferencesDataSource.modelGender

    override suspend fun setModelGender(gender: ModelGender) {
        preferencesDataSource.setModelGender(gender)
    }

    override val sessionAnimationsEnabled: Flow<Boolean> = preferencesDataSource.sessionAnimationsEnabled

    override suspend fun setSessionAnimationsEnabled(enabled: Boolean) {
        preferencesDataSource.setSessionAnimationsEnabled(enabled)
    }

    override val animationSpeed: Flow<AnimationSpeed> = preferencesDataSource.animationSpeed

    override suspend fun setAnimationSpeed(speed: AnimationSpeed) {
        preferencesDataSource.setAnimationSpeed(speed)
    }

    override suspend fun createProfile(name: String, colorIndex: Int): Long {
        val profile = Profile(name = name, colorIndex = colorIndex, createdAt = Clock.System.now())
        return profileDao.insert(profile.asEntity())
    }

    override suspend fun renameProfile(profile: Profile, newName: String) {
        profileDao.update(profile.copy(name = newName).asEntity())
    }

    override suspend fun deleteProfile(profile: Profile) {
        avatarImageStore.deleteAvatarFile(profile.avatarFilePath)
        garminKeyStore.remove(profile.id)
        profileDao.delete(profile.asEntity())
    }

    override val weightUnit: Flow<WeightUnit> =
        observeCurrentProfile().map { it?.weightUnit ?: WeightUnit.KG }.distinctUntilChanged()

    override suspend fun setWeightUnit(profileId: Long, unit: WeightUnit) {
        profileDao.updateWeightUnit(profileId, unit.name)
    }

    override suspend fun setWeeklySessionGoal(profileId: Long, goal: Int?) {
        profileDao.updateWeeklySessionGoal(profileId, goal?.coerceIn(MIN_WEEKLY_SESSION_GOAL, MAX_WEEKLY_SESSION_GOAL))
    }

    override suspend fun setTimerSoundEnabled(profileId: Long, enabled: Boolean) {
        profileDao.updateTimerSoundEnabled(profileId, enabled)
    }

    override suspend fun setSpeechCues(profileId: Long, cues: Set<SpeechCue>) {
        profileDao.updateSpeechCues(profileId, SpeechCue.toStorage(cues))
    }

    override suspend fun setTimerCountdownSeconds(profileId: Long, seconds: Int) {
        profileDao.updateTimerCountdownSeconds(
            profileId,
            seconds.coerceIn(MIN_TIMER_COUNTDOWN_SECONDS, MAX_TIMER_COUNTDOWN_SECONDS),
        )
    }

    override suspend fun setTimerWorkColor(profileId: Long, argb: Int) {
        profileDao.updateTimerWorkColorArgb(profileId, argb)
    }

    override suspend fun setTimerRestColor(profileId: Long, argb: Int) {
        profileDao.updateTimerRestColorArgb(profileId, argb)
    }

    override suspend fun updateAvatarFromUri(profile: Profile, uri: Uri) {
        val newPath = avatarImageStore.persistAvatarFrom(uri, profile.id) ?: return
        avatarImageStore.deleteAvatarFile(profile.avatarFilePath)
        profileDao.updateAvatarFilePath(profile.id, newPath)
    }

    override suspend fun updateAvatarPreset(profile: Profile, presetKey: String) {
        avatarImageStore.deleteAvatarFile(profile.avatarFilePath)
        profileDao.updateAvatarPreset(profile.id, presetKey)
    }

    override fun createAvatarCaptureUri(): Uri = avatarImageStore.createCaptureUri()
}
