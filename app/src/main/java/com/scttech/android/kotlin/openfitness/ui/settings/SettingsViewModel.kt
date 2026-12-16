package com.scttech.android.kotlin.openfitness.ui.settings

import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue
import com.scttech.android.kotlin.openfitness.domain.model.ThemeMode
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.ui.common.timer.timerColorPrefs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        profileRepository.observeCurrentProfile(),
        profileRepository.themeMode,
        profileRepository.skinTone,
        profileRepository.modelGender,
        profileRepository.sessionAnimationsEnabled,
    ) { profile: Profile?, themeMode: ThemeMode, skinTone: SkinTone, modelGender: ModelGender, sessionAnimations: Boolean ->
        if (profile == null) {
            SettingsUiState.Loading
        } else {
            val colors = profile.timerColorPrefs()
            SettingsUiState.Success(
                currentProfile = profile,
                timerSoundEnabled = profile.timerSoundEnabled,
                speechCues = profile.speechCues,
                timerCountdownSeconds = profile.timerCountdownSeconds,
                timerWorkColor = colors.workColor,
                timerRestColor = colors.restColor,
                themeMode = themeMode,
                skinTone = skinTone,
                modelGender = modelGender,
                sessionAnimationsEnabled = sessionAnimations,
            )
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5.seconds),
            initialValue = SettingsUiState.Loading,
        )

    fun renameProfile(profile: Profile, newName: String) {
        viewModelScope.launch {
            profileRepository.renameProfile(profile, newName)
        }
    }

    fun deleteProfile(profile: Profile) {
        viewModelScope.launch {
            profileRepository.deleteProfile(profile)
            profileRepository.setCurrentProfile(null)
        }
    }

    /** Clears the active profile so the profile picker doesn't immediately navigate back here. */
    fun switchProfile(onSwitched: () -> Unit) {
        viewModelScope.launch {
            profileRepository.setCurrentProfile(null)
            onSwitched()
        }
    }

    fun setWeightUnit(unit: WeightUnit) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            profileRepository.setWeightUnit(profileId, unit)
        }
    }

    fun setTimerSoundEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            profileRepository.setTimerSoundEnabled(profileId, enabled)
        }
    }

    fun setSpeechCueEnabled(cue: SpeechCue, enabled: Boolean) {
        viewModelScope.launch {
            val profile = profileRepository.observeCurrentProfile().filterNotNull().first()
            val cues = if (enabled) profile.speechCues + cue else profile.speechCues - cue
            profileRepository.setSpeechCues(profile.id, cues)
        }
    }

    fun setTimerCountdownSeconds(seconds: Int) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            profileRepository.setTimerCountdownSeconds(profileId, seconds)
        }
    }

    fun setTimerWorkColor(color: Color) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            profileRepository.setTimerWorkColor(profileId, color.toArgb())
        }
    }

    fun setTimerRestColor(color: Color) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            profileRepository.setTimerRestColor(profileId, color.toArgb())
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            profileRepository.setThemeMode(mode)
        }
    }

    fun setSkinTone(tone: SkinTone) {
        viewModelScope.launch {
            profileRepository.setSkinTone(tone)
        }
    }

    fun setModelGender(gender: ModelGender) {
        viewModelScope.launch {
            profileRepository.setModelGender(gender)
        }
    }

    fun setSessionAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            profileRepository.setSessionAnimationsEnabled(enabled)
        }
    }

    fun updateAvatarFromUri(profile: Profile, uri: Uri) {
        viewModelScope.launch { profileRepository.updateAvatarFromUri(profile, uri) }
    }

    fun updateAvatarPreset(profile: Profile, presetKey: String) {
        viewModelScope.launch { profileRepository.updateAvatarPreset(profile, presetKey) }
    }

    fun createAvatarCaptureUri(): Uri = profileRepository.createAvatarCaptureUri()
}
