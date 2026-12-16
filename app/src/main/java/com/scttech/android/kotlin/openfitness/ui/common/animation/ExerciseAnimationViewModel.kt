package com.scttech.android.kotlin.openfitness.ui.common.animation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds

/** Holds the library's exercise -> clip lookup for the screens that run a workout. */
@HiltViewModel
class ExerciseAnimationViewModel @Inject constructor(
    exerciseRepository: ExerciseRepository,
    profileRepository: ProfileRepository,
) : ViewModel() {

    val clips: StateFlow<ExerciseClips> = exerciseRepository.observeExercises()
        .map { ExerciseClips(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), ExerciseClips.Empty)

    /** Null until the setting has been read, so a session the user turned this off for never flashes the figure. */
    val enabled: StateFlow<Boolean?> = profileRepository.sessionAnimationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), null)
}

/**
 * Shows the animation for an exercise in a workout or program, or nothing when the library has no clip
 * for it. [exerciseId] is the library link when there is one; [exerciseName] covers template workouts that have none.
 * Also shows nothing when the user has turned session animations off in settings.
 */
@Composable
fun ExerciseAnimationFor(
    exerciseId: Long?,
    exerciseName: String,
    modifier: Modifier,
    viewModel: ExerciseAnimationViewModel = hiltViewModel(),
) {
    val enabled by viewModel.enabled.collectAsStateWithLifecycle()
    if (enabled != true) return
    val clips by viewModel.clips.collectAsStateWithLifecycle()
    val clip = clips.resolve(exerciseId, exerciseName) ?: return
    ExerciseAnimationView(
        animationName = clip,
        contentDescription = stringResource(R.string.animated_demonstration_of, exerciseName),
        modifier = modifier,
    )
}
