package com.scttech.android.kotlin.openfitness.ui.session

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.record.PersonalRecordTracker
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.domain.model.PerformedSet
import com.scttech.android.kotlin.openfitness.domain.model.SessionResult
import com.scttech.android.kotlin.openfitness.domain.model.WeightUnit
import com.scttech.android.kotlin.openfitness.domain.model.Workout
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutExercise
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutSession
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyle
import com.scttech.android.kotlin.openfitness.domain.model.WorkoutStyleConfig
import com.scttech.android.kotlin.openfitness.ui.common.MotivationalMessages
import com.scttech.android.kotlin.openfitness.ui.common.UiText
import com.scttech.android.kotlin.openfitness.ui.common.timer.PhaseTimerController
import com.scttech.android.kotlin.openfitness.ui.common.timer.PhaseTimerState
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerColorPrefs
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerPhase
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerPhaseKind
import com.scttech.android.kotlin.openfitness.ui.common.timer.TimerAudio
import com.scttech.android.kotlin.openfitness.ui.common.timer.timerColorPrefs
import com.scttech.android.kotlin.openfitness.ui.navigation.ActiveSessionRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.WhileSubscribed
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Duration.Companion.seconds

@HiltViewModel
class ActiveSessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    private val sessionRepository: SessionRepository,
    private val personalRecordTracker: PersonalRecordTracker,
    private val profileRepository: ProfileRepository,
    @ApplicationContext context: Context,
) : ViewModel() {

    private val route: ActiveSessionRoute = savedStateHandle.toRoute()

    private val _uiState = MutableStateFlow<ActiveSessionUiState>(ActiveSessionUiState.Loading)
    val uiState: StateFlow<ActiveSessionUiState> = _uiState.asStateFlow()

    val timerColors: StateFlow<TimerColorPrefs> = profileRepository.observeCurrentProfile()
        .map { it.timerColorPrefs() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5.seconds), TimerColorPrefs())

    private lateinit var workout: Workout

    /** Weight text fields are entered/shown in this unit; logged sets are always stored in kilograms. */
    private var weightUnit = WeightUnit.KG
    private val startedAt = Clock.System.now()

    // Density-only running counter/ticker - a free-running stopwatch, not a phase timer.
    private var densityElapsed = 0
    private var densityTickerJob: Job? = null

    private var tabataStarted = false
    private var emomStarted = false
    private var followAlongStarted = false
    private val audio = TimerAudio(context)

    private val tabataTimer = workoutTimer(onAllPhasesComplete = ::finishTabata)
    private val emomTimer = workoutTimer(onAllPhasesComplete = ::finishEmom)
    private val followAlongTimer = workoutTimer(onAllPhasesComplete = ::finishFollowAlong)
    private val restTimer = PhaseTimerController(
        scope = viewModelScope,
        onPhaseStart = audio::onPhaseStart,
        onTick = audio::onTick,
        onPhaseComplete = {
            audio.onPhaseComplete()
            audio.onRestOver()
        },
    )

    /** A timer that runs a whole workout's phases, announcing each one and the end of the workout. */
    private fun workoutTimer(onAllPhasesComplete: () -> Unit) = PhaseTimerController(
        scope = viewModelScope,
        onPhaseStart = audio::onPhaseStart,
        onTick = audio::onTick,
        onPhaseComplete = { audio.onPhaseComplete() },
        onAllPhasesComplete = {
            audio.onWorkoutComplete()
            onAllPhasesComplete()
        },
    )

    init {
        viewModelScope.launch {
            profileRepository.observeCurrentProfile().collect(audio::applyPreferences)
        }
        viewModelScope.launch {
            val loaded = workoutRepository.observeWorkout(route.workoutId).first() ?: return@launch
            workout = loaded
            weightUnit = profileRepository.weightUnit.first()
            _uiState.value = initialStateFor(loaded)
        }
        viewModelScope.launch {
            tabataTimer.state.collect { timerState ->
                _uiState.update { current ->
                    (current as? ActiveSessionUiState.TabataSession)?.copy(timerState = timerState) ?: current
                }
            }
        }
        viewModelScope.launch {
            emomTimer.state.collect { timerState ->
                _uiState.update { current ->
                    (current as? ActiveSessionUiState.EmomSession)?.copy(timerState = timerState) ?: current
                }
            }
        }
        viewModelScope.launch {
            restTimer.state.collect { timerState ->
                _uiState.update { current ->
                    (current as? ActiveSessionUiState.SetLoggingSession)?.copy(
                        restTimerState = timerState.takeIf { it.phases.isNotEmpty() && !it.isFinished },
                    ) ?: current
                }
            }
        }
        viewModelScope.launch {
            followAlongTimer.state.collect { timerState ->
                _uiState.update { current ->
                    (current as? ActiveSessionUiState.FollowAlongSession)?.copy(timerState = timerState) ?: current
                }
            }
        }
    }

    private fun initialStateFor(workout: Workout): ActiveSessionUiState = when (val config = workout.styleConfig) {
        is WorkoutStyleConfig.Tabata -> tabataState(workout, config)
        is WorkoutStyleConfig.Density -> densityState(workout, config)
        is WorkoutStyleConfig.GreaseTheGroove -> greaseTheGrooveState(workout, config)
        is WorkoutStyleConfig.Pyramid -> pyramidState(workout, config)
        is WorkoutStyleConfig.StepLoading -> stepLoadingState(workout, config)
        is WorkoutStyleConfig.Emom -> emomState(workout, config)
        is WorkoutStyleConfig.FollowAlong -> followAlongState(workout)
    }

    private fun tabataState(workout: Workout, config: WorkoutStyleConfig.Tabata): ActiveSessionUiState {
        val exercises = workout.exercises.sortedBy { it.order }.ifEmpty { listOf(WorkoutExercise(order = 0, name = workout.name)) }
        val phases = buildTabataPhases(config, exercises)
        return ActiveSessionUiState.TabataSession(
            workoutName = workout.name,
            timerState = PhaseTimerState(phases = phases, secondsRemaining = phases.firstOrNull()?.seconds ?: 0),
            isFinished = false,
        )
    }

    private fun densityState(workout: Workout, config: WorkoutStyleConfig.Density) = ActiveSessionUiState.DensitySession(
        workoutName = workout.name,
        config = config,
        exercises = workout.exercises.sortedBy { it.order },
        elapsedSeconds = 0,
        roundsCompleted = 0,
        isRunning = false,
        isFinished = false,
    )

    private fun greaseTheGrooveState(workout: Workout, config: WorkoutStyleConfig.GreaseTheGroove) = ActiveSessionUiState.SetLoggingSession(
        workoutName = workout.name,
        style = WorkoutStyle.GREASE_THE_GROOVE,
        exerciseName = config.exerciseName,
        exerciseId = workout.exercises.firstOrNull()?.exerciseId,
        targetDescription = UiText.Resource(
            R.string.gtg_target,
            UiText.Plural(R.plurals.reps_count, config.repsPerSet),
            UiText.Plural(R.plurals.sets_count, config.targetSetsPerDay),
        ),
        nextSetTargetReps = config.repsPerSet,
        nextSetTargetWeightKg = null,
        loggedSets = emptyList(),
        repsInput = config.repsPerSet.toString(),
        weightInput = "",
        isFinished = false,
        totalSets = null,
    )

    private fun pyramidState(workout: Workout, config: WorkoutStyleConfig.Pyramid): ActiveSessionUiState {
        val scheme = config.repScheme()
        return ActiveSessionUiState.SetLoggingSession(
            workoutName = workout.name,
            style = WorkoutStyle.PYRAMID,
            exerciseName = workout.exercises.firstOrNull()?.name ?: workout.name,
            exerciseId = workout.exercises.firstOrNull()?.exerciseId,
            targetDescription = UiText.Resource(R.string.pyramid_scheme, scheme.joinToString("-")),
            nextSetTargetReps = scheme.firstOrNull(),
            nextSetTargetWeightKg = null,
            loggedSets = emptyList(),
            repsInput = scheme.firstOrNull()?.toString().orEmpty(),
            weightInput = "",
            isFinished = false,
            totalSets = scheme.size,
        )
    }

    private fun stepLoadingState(workout: Workout, config: WorkoutStyleConfig.StepLoading) = ActiveSessionUiState.SetLoggingSession(
        workoutName = workout.name,
        style = WorkoutStyle.STEP_LOADING,
        exerciseName = workout.exercises.firstOrNull()?.name ?: workout.name,
        exerciseId = workout.exercises.firstOrNull()?.exerciseId,
        targetDescription = UiText.Resource(
            R.string.step_loading_target,
            UiText.Plural(R.plurals.sets_count, config.setCount),
            UiText.Plural(R.plurals.reps_count, config.repsPerSet),
        ),
        nextSetTargetReps = config.repsPerSet,
        nextSetTargetWeightKg = config.weightForSet(0),
        loggedSets = emptyList(),
        repsInput = config.repsPerSet.toString(),
        weightInput = weightUnit.formatValue(config.weightForSet(0)),
        isFinished = false,
        totalSets = config.setCount,
    )

    private fun emomState(workout: Workout, config: WorkoutStyleConfig.Emom): ActiveSessionUiState {
        val exercises = workout.exercises.sortedBy { it.order }.ifEmpty { listOf(WorkoutExercise(order = 0, name = workout.name)) }
        val phases = buildEmomPhases(config, exercises)
        return ActiveSessionUiState.EmomSession(
            workoutName = workout.name,
            config = config,
            timerState = PhaseTimerState(phases = phases, secondsRemaining = phases.firstOrNull()?.seconds ?: 0),
            isFinished = false,
        )
    }

    private fun followAlongState(workout: Workout): ActiveSessionUiState {
        val exercises = workout.exercises.sortedBy { it.order }
        val phases = buildFollowAlongPhases(exercises)
        return ActiveSessionUiState.FollowAlongSession(
            workoutName = workout.name,
            timerState = PhaseTimerState(phases = phases, secondsRemaining = phases.firstOrNull()?.seconds ?: 0),
            isFinished = false,
        )
    }

    // ---- Tabata timer ----

    private fun buildTabataPhases(config: WorkoutStyleConfig.Tabata, exercises: List<WorkoutExercise>): List<TimerPhase> {
        val phases = mutableListOf<TimerPhase>()
        for (cycle in 1..config.cycles) {
            for (round in 1..config.roundsPerCycle) {
                val roundLabel = if (config.cycles > 1) {
                    UiText.Resource(R.string.round_and_cycle, round, config.roundsPerCycle, cycle, config.cycles)
                } else {
                    UiText.Resource(R.string.round_of, round, config.roundsPerCycle)
                }
                exercises.forEachIndexed { index, exercise ->
                    phases += TimerPhase(TimerPhaseKind.WORK, UiText.Raw(exercise.name), config.workSeconds, roundLabel, exercise.exerciseId)
                    if (index < exercises.lastIndex) {
                        phases += TimerPhase(TimerPhaseKind.REST, UiText.Resource(R.string.rest), config.restSeconds, roundLabel)
                    }
                }
                val isLastRoundOfLastCycle = cycle == config.cycles && round == config.roundsPerCycle
                if (!isLastRoundOfLastCycle) {
                    phases += TimerPhase(TimerPhaseKind.REST, UiText.Resource(R.string.round_rest), config.restBetweenCyclesSeconds, roundLabel)
                }
            }
        }
        return phases
    }

    fun toggleTabataRunning() {
        val state = _uiState.value as? ActiveSessionUiState.TabataSession ?: return
        when {
            !tabataStarted -> {
                tabataStarted = true
                tabataTimer.start(state.timerState.phases)
            }
            state.timerState.isRunning -> tabataTimer.pause()
            else -> tabataTimer.resume()
        }
    }

    fun skipTabataPhase() = tabataTimer.skip()

    private fun finishTabata() {
        if (!::workout.isInitialized) return
        _uiState.update {
            (it as? ActiveSessionUiState.TabataSession)
                ?.copy(isFinished = true, completionMessage = MotivationalMessages.random())
                ?: it
        }
        val config = workout.styleConfig as? WorkoutStyleConfig.Tabata ?: return
        saveSession(
            SessionResult.TabataResult(
                roundsCompleted = config.roundsPerCycle * config.cycles,
                cyclesCompleted = config.cycles,
            ),
        )
        markFinished()
    }

    // ---- EMOM timer ----

    private fun buildEmomPhases(config: WorkoutStyleConfig.Emom, exercises: List<WorkoutExercise>): List<TimerPhase> {
        val phases = mutableListOf<TimerPhase>()
        for (round in 1..config.rounds) {
            val roundLabel = UiText.Plural(R.plurals.emom_round, config.repGoal, round, config.rounds, config.repGoal)
            exercises.forEach { exercise ->
                phases += TimerPhase(TimerPhaseKind.WORK, UiText.Raw(exercise.name), EMOM_MINUTE_SECONDS, roundLabel, exercise.exerciseId)
            }
            if (round < config.rounds) {
                phases += TimerPhase(TimerPhaseKind.REST, UiText.Resource(R.string.rest), config.restBetweenRoundsSeconds, roundLabel)
            }
        }
        return phases
    }

    fun toggleEmomRunning() {
        val state = _uiState.value as? ActiveSessionUiState.EmomSession ?: return
        when {
            !emomStarted -> {
                emomStarted = true
                emomTimer.start(state.timerState.phases)
            }
            state.timerState.isRunning -> emomTimer.pause()
            else -> emomTimer.resume()
        }
    }

    fun skipEmomPhase() = emomTimer.skip()

    private fun finishEmom() {
        if (!::workout.isInitialized) return
        _uiState.update {
            (it as? ActiveSessionUiState.EmomSession)
                ?.copy(isFinished = true, completionMessage = MotivationalMessages.random())
                ?: it
        }
        val config = workout.styleConfig as? WorkoutStyleConfig.Emom ?: return
        saveSession(SessionResult.EmomResult(roundsCompleted = config.rounds))
        markFinished()
    }

    // ---- Follow Along timer ----

    /** One phase per step, in order - no rounds/cycles multiplication, since each step already carries its own duration. */
    private fun buildFollowAlongPhases(exercises: List<WorkoutExercise>): List<TimerPhase> = exercises.map { exercise ->
        if (exercise.isRest) {
            TimerPhase(TimerPhaseKind.REST, UiText.Resource(R.string.rest), exercise.targetDurationSeconds ?: 0)
        } else {
            TimerPhase(TimerPhaseKind.WORK, UiText.Raw(exercise.name), exercise.targetDurationSeconds ?: 30, exerciseId = exercise.exerciseId)
        }
    }

    fun toggleFollowAlongRunning() {
        val state = _uiState.value as? ActiveSessionUiState.FollowAlongSession ?: return
        when {
            !followAlongStarted -> {
                followAlongStarted = true
                followAlongTimer.start(state.timerState.phases)
            }
            state.timerState.isRunning -> followAlongTimer.pause()
            else -> followAlongTimer.resume()
        }
    }

    fun skipFollowAlongPhase() = followAlongTimer.skip()

    private fun finishFollowAlong() {
        if (!::workout.isInitialized) return
        _uiState.update {
            (it as? ActiveSessionUiState.FollowAlongSession)
                ?.copy(isFinished = true, completionMessage = MotivationalMessages.random())
                ?: it
        }
        saveSession(SessionResult.FollowAlongResult(exercisesCompleted = workout.exercises.count { !it.isRest }))
        markFinished()
    }

    // ---- Density timer (a free-running stopwatch, not phase-based) ----

    fun toggleDensityRunning() {
        val state = _uiState.value as? ActiveSessionUiState.DensitySession ?: return
        if (state.isRunning) {
            densityTickerJob?.cancel()
            _uiState.update { (it as ActiveSessionUiState.DensitySession).copy(isRunning = false) }
        } else {
            _uiState.update { (it as ActiveSessionUiState.DensitySession).copy(isRunning = true) }
            densityTickerJob = viewModelScope.launch {
                while (true) {
                    delay(1.seconds)
                    densityElapsed++
                    _uiState.update { (it as ActiveSessionUiState.DensitySession).copy(elapsedSeconds = densityElapsed) }
                }
            }
        }
    }

    fun incrementDensityRounds() {
        _uiState.update {
            val state = it as? ActiveSessionUiState.DensitySession ?: return@update it
            state.copy(roundsCompleted = state.roundsCompleted + 1)
        }
    }

    fun finishDensity() {
        val state = _uiState.value as? ActiveSessionUiState.DensitySession ?: return
        densityTickerJob?.cancel()
        _uiState.update {
            state.copy(isRunning = false, isFinished = true, completionMessage = MotivationalMessages.random())
        }
        saveSession(SessionResult.DensityResult(roundsCompleted = state.roundsCompleted, elapsedSeconds = densityElapsed))
        markFinished()
    }

    // ---- Set-logging styles (GTG, Pyramid, Step-Loading) ----

    fun updateRepsInput(value: String) {
        _uiState.update { (it as? ActiveSessionUiState.SetLoggingSession)?.copy(repsInput = value) ?: it }
    }

    fun updateWeightInput(value: String) {
        _uiState.update { (it as? ActiveSessionUiState.SetLoggingSession)?.copy(weightInput = value) ?: it }
    }

    fun logSet() {
        val state = _uiState.value as? ActiveSessionUiState.SetLoggingSession ?: return
        val nextIndex = state.loggedSets.size
        val newSet = PerformedSet(
            exerciseName = state.exerciseName,
            setIndex = nextIndex,
            reps = state.repsInput.toIntOrNull(),
            weightKg = state.weightInput.toDoubleOrNull()?.let(weightUnit::toKg),
        )
        val loggedSets = state.loggedSets + newSet
        val totalSets = state.totalSets
        if (totalSets != null && loggedSets.size >= totalSets) {
            completeSetLogging(state.copy(loggedSets = loggedSets))
        } else {
            val nextTarget = nextSetTarget(loggedSets.size)
            _uiState.update {
                state.copy(
                    loggedSets = loggedSets,
                    nextSetTargetReps = nextTarget.first,
                    nextSetTargetWeightKg = nextTarget.second,
                    repsInput = nextTarget.first?.toString() ?: state.repsInput,
                    weightInput = nextTarget.second?.let(weightUnit::formatValue) ?: state.weightInput,
                )
            }
            val restSeconds = restSecondsFor(workout.styleConfig)
            if (restSeconds > 0) {
                restTimer.start(listOf(TimerPhase(TimerPhaseKind.REST, UiText.Resource(R.string.rest), restSeconds)))
            }
        }
    }

    fun skipRest() = restTimer.skip()

    fun toggleRestRunning() {
        if (restTimer.state.value.isRunning) restTimer.pause() else restTimer.resume()
    }

    private fun restSecondsFor(config: WorkoutStyleConfig): Int = when (config) {
        is WorkoutStyleConfig.GreaseTheGroove -> config.minRestMinutesBetweenSets * 60
        is WorkoutStyleConfig.Pyramid -> config.restSeconds
        is WorkoutStyleConfig.StepLoading -> config.restSeconds
        else -> 0
    }

    private fun nextSetTarget(completedSets: Int): Pair<Int?, Double?> = when (val config = workout.styleConfig) {
        is WorkoutStyleConfig.GreaseTheGroove -> config.repsPerSet to null
        is WorkoutStyleConfig.Pyramid -> config.repScheme().getOrNull(completedSets) to null
        is WorkoutStyleConfig.StepLoading -> config.repsPerSet to config.weightForSet(completedSets)
        else -> null to null
    }

    fun finishSetLoggingSession() {
        val state = _uiState.value as? ActiveSessionUiState.SetLoggingSession ?: return
        completeSetLogging(state)
    }

    private fun completeSetLogging(state: ActiveSessionUiState.SetLoggingSession) {
        restTimer.stop()
        _uiState.update { state.copy(isFinished = true, completionMessage = MotivationalMessages.random(), restTimerState = null) }
        val result: SessionResult = when (state.style) {
            WorkoutStyle.GREASE_THE_GROOVE -> SessionResult.GreaseTheGrooveResult(state.loggedSets)
            WorkoutStyle.PYRAMID -> SessionResult.PyramidResult(state.loggedSets)
            WorkoutStyle.STEP_LOADING -> SessionResult.StepLoadingResult(state.loggedSets)
            else -> SessionResult.GreaseTheGrooveResult(state.loggedSets)
        }
        saveSession(result) { profileId ->
            // Compared before the save, so the session is measured against the history before it.
            val newRecords = personalRecordTracker.newRecordsIn(profileId, state.loggedSets)
            _uiState.update { (it as? ActiveSessionUiState.SetLoggingSession)?.copy(newRecords = newRecords) ?: it }
        }
        markFinished()
    }

    // ---- Shared ----

    private var finished = false

    private fun markFinished() {
        finished = true
    }

    val isSessionFinished: Boolean get() = finished

    private fun saveSession(result: SessionResult, beforeSave: suspend (profileId: Long) -> Unit = {}) {
        viewModelScope.launch {
            val profileId = profileRepository.currentProfileId.filterNotNull().first()
            beforeSave(profileId)
            sessionRepository.startSession(
                WorkoutSession(
                    profileId = profileId,
                    workoutId = workout.id,
                    workoutName = workout.name,
                    style = workout.style,
                    startedAt = startedAt,
                    completedAt = Clock.System.now(),
                    result = result,
                ),
            )
        }
    }

    override fun onCleared() {
        densityTickerJob?.cancel()
        tabataTimer.stop()
        emomTimer.stop()
        restTimer.stop()
        followAlongTimer.stop()
        audio.release()
    }

    private companion object {
        const val EMOM_MINUTE_SECONDS = 60
    }
}
