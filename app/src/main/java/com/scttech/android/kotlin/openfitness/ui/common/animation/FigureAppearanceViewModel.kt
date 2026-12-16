package com.scttech.android.kotlin.openfitness.ui.common.animation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.domain.model.AnimationSpeed
import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.model.SkinTone
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

/** Feeds the user's choice of body, skin tone and playback speed to the animated figure. */
@HiltViewModel
class FigureAppearanceViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
) : ViewModel() {
    val skinTone: StateFlow<SkinTone> = profileRepository.skinTone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), SkinTone.ORIGINAL)

    /** Null until the setting has been read, so the view does not load one model only to swap it for the other. */
    val modelGender: StateFlow<ModelGender?> = profileRepository.modelGender
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)

    val speed: StateFlow<AnimationSpeed> = profileRepository.animationSpeed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), AnimationSpeed.NORMAL)

    /** Saved app-wide, so a speed picked on an exercise's page carries into workouts too. */
    fun cycleSpeed() {
        viewModelScope.launch { profileRepository.setAnimationSpeed(speed.value.next()) }
    }
}
