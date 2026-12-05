package com.scttech.android.kotlin.openfitness.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.scttech.android.kotlin.openfitness.domain.model.AnimationSpeed
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import com.scttech.android.kotlin.openfitness.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val CURRENT_PROFILE_ID = longPreferencesKey("current_profile_id")
private val THEME_MODE = stringPreferencesKey("theme_mode")
private val SKIN_TONE = stringPreferencesKey("skin_tone")
private val MODEL_GENDER = stringPreferencesKey("model_gender")
private val SESSION_ANIMATIONS = booleanPreferencesKey("session_animations")
private val ANIMATION_SPEED = stringPreferencesKey("animation_speed")

/** Remembers which profile ("save slot") was last active, so the app can resume into it. */
@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val currentProfileId: Flow<Long?> = dataStore.data.map { it[CURRENT_PROFILE_ID] }

    suspend fun setCurrentProfileId(profileId: Long?) {
        dataStore.edit { prefs ->
            if (profileId == null) prefs.remove(CURRENT_PROFILE_ID) else prefs[CURRENT_PROFILE_ID] = profileId
        }
    }

    /** App-wide, independent of which profile is active. */
    val themeMode: Flow<ThemeMode> = dataStore.data.map { prefs ->
        prefs[THEME_MODE]?.let { name -> runCatching { ThemeMode.valueOf(name) }.getOrNull() } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs -> prefs[THEME_MODE] = mode.name }
    }

    /** App-wide skin tone of the figure in the exercise animations. */
    val skinTone: Flow<SkinTone> = dataStore.data.map { prefs ->
        prefs[SKIN_TONE]?.let { name -> runCatching { SkinTone.valueOf(name) }.getOrNull() } ?: SkinTone.ORIGINAL
    }

    suspend fun setSkinTone(tone: SkinTone) {
        dataStore.edit { prefs -> prefs[SKIN_TONE] = tone.name }
    }

    /** App-wide choice of which body demonstrates the exercises. */
    val modelGender: Flow<ModelGender> = dataStore.data.map { prefs ->
        prefs[MODEL_GENDER]?.let { name -> runCatching { ModelGender.valueOf(name) }.getOrNull() } ?: ModelGender.MALE
    }

    suspend fun setModelGender(gender: ModelGender) {
        dataStore.edit { prefs -> prefs[MODEL_GENDER] = gender.name }
    }

    /** App-wide: whether workout and program sessions show the exercise animation. On unless turned off. */
    val sessionAnimationsEnabled: Flow<Boolean> = dataStore.data.map { prefs -> prefs[SESSION_ANIMATIONS] ?: true }

    suspend fun setSessionAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[SESSION_ANIMATIONS] = enabled }
    }

    /** App-wide playback speed of the exercise animations. */
    val animationSpeed: Flow<AnimationSpeed> = dataStore.data.map { prefs ->
        prefs[ANIMATION_SPEED]?.let { name -> runCatching { AnimationSpeed.valueOf(name) }.getOrNull() } ?: AnimationSpeed.NORMAL
    }

    suspend fun setAnimationSpeed(speed: AnimationSpeed) {
        dataStore.edit { prefs -> prefs[ANIMATION_SPEED] = speed.name }
    }
}
