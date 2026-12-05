package com.scttech.android.kotlin.openfitness.ui.common.timer

import android.content.Context
import com.scttech.android.kotlin.openfitness.domain.model.DEFAULT_TIMER_COUNTDOWN_SECONDS
import com.scttech.android.kotlin.openfitness.domain.model.Profile
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue

/**
 * The sounds a session's timers make: countdown beeps and, when the profile turns them on, spoken cues.
 * Wire a [PhaseTimerController]'s callbacks to the matching functions here, keep it in step with the
 * profile through [applyPreferences], and [release] it when the session ends.
 */
class TimerAudio(private val context: Context) {
    private val beeps = TimerSoundPlayer()
    private val speech = SpeechCuePlayer(context)

    private var soundEnabled = true
    private var speechCues = emptySet<SpeechCue>()
    private var countdownSeconds = DEFAULT_TIMER_COUNTDOWN_SECONDS

    fun applyPreferences(profile: Profile?) {
        soundEnabled = profile?.timerSoundEnabled ?: true
        speechCues = profile?.speechCues.orEmpty()
        countdownSeconds = profile?.timerCountdownSeconds ?: DEFAULT_TIMER_COUNTDOWN_SECONDS
    }

    fun onPhaseStart(state: PhaseTimerState) {
        state.currentPhase?.let { say(TimerCues.phaseStart(it, state.nextPhase)) }
    }

    fun onTick(secondsRemaining: Int, phase: TimerPhase) {
        if (soundEnabled && secondsRemaining in 1..countdownSeconds) beeps.playTick()
        TimerCues.tick(secondsRemaining, phase, countdownSeconds)?.let(::say)
    }

    fun onPhaseComplete() {
        if (soundEnabled) beeps.playPhaseComplete()
    }

    /** A rest between logged sets ran out. */
    fun onRestOver() = say(TimerCues.restOver)

    fun onWorkoutComplete() = say(TimerCues.workoutComplete)

    private fun say(cue: Cue) {
        if (cue.kind in speechCues) speech.speak(cue.text.resolve(context))
    }

    fun release() {
        beeps.release()
        speech.release()
    }
}
