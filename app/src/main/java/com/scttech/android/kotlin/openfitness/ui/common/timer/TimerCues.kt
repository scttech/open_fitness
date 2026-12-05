package com.scttech.android.kotlin.openfitness.ui.common.timer

import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue
import com.scttech.android.kotlin.openfitness.ui.common.UiText
import kotlin.random.Random

/** Something a timer could say aloud, tagged with its [kind] so a profile can turn that kind off. */
data class Cue(val kind: SpeechCue, val text: UiText)

/** What a timer says aloud, and when. Kept apart from the speech engine so it can be tested. */
object TimerCues {
    /** Work phases shorter than this get no halfway call: it would come right after the exercise name. */
    const val MIN_HALFWAY_SECONDS = 20

    /** Work phases shorter than this get no "almost there" call: shorter ones already end on the beeps. */
    const val MIN_ALMOST_THERE_SECONDS = 40

    /** How long before the countdown beeps start the "almost there" call comes, so it ends before them. */
    const val ALMOST_THERE_LEAD_SECONDS = 3

    /** The fewest seconds between the halfway and "almost there" calls, so one never cuts the other off. */
    const val MIN_SECONDS_BETWEEN_CUES = 5

    /** The halfway call varies, so a long workout doesn't repeat the same words every interval. */
    val halfwayCues: List<Int> = listOf(
        R.string.cue_halfway_1,
        R.string.cue_halfway_2,
        R.string.cue_halfway_3,
        R.string.cue_halfway_4,
        R.string.cue_halfway_5,
        R.string.cue_halfway_6,
    )

    /** Called near the end of a long work phase, varied like [halfwayCues]. */
    val almostThereCues: List<Int> = listOf(
        R.string.cue_almost_there_1,
        R.string.cue_almost_there_2,
        R.string.cue_almost_there_3,
        R.string.cue_almost_there_4,
        R.string.cue_almost_there_5,
        R.string.cue_almost_there_6,
    )

    /** The exercise name for a work phase; for a rest, the rest and what comes after it. */
    fun phaseStart(phase: TimerPhase, next: TimerPhase?): Cue = when {
        phase.kind == TimerPhaseKind.WORK -> Cue(SpeechCue.EXERCISE, phase.label)
        next?.kind == TimerPhaseKind.WORK -> Cue(SpeechCue.REST, UiText.Resource(R.string.cue_rest_next, phase.label, next.label))
        else -> Cue(SpeechCue.REST, phase.label)
    }

    /**
     * During a work phase: one of the [halfwayCues] at its midpoint, and one of the [almostThereCues] just
     * before the countdown beeps of a long one. A call that would land inside the beeps, or too close to the
     * other call, is skipped, so cues never talk over each other or the beeps.
     */
    fun tick(secondsRemaining: Int, phase: TimerPhase, countdownSeconds: Int, random: Random = Random.Default): Cue? {
        if (phase.kind != TimerPhaseKind.WORK) return null
        val half = phase.seconds / 2
        val almostThereAt = countdownSeconds + ALMOST_THERE_LEAD_SECONDS
        val isHalfway = phase.seconds >= MIN_HALFWAY_SECONDS && half > countdownSeconds && secondsRemaining == half
        val isAlmostThere = phase.seconds >= MIN_ALMOST_THERE_SECONDS &&
            half - almostThereAt >= MIN_SECONDS_BETWEEN_CUES &&
            secondsRemaining == almostThereAt
        return when {
            isHalfway -> Cue(SpeechCue.HALFWAY, UiText.Resource(halfwayCues.random(random)))
            isAlmostThere -> Cue(SpeechCue.ALMOST_THERE, UiText.Resource(almostThereCues.random(random)))
            else -> null
        }
    }

    val restOver = Cue(SpeechCue.REST, UiText.Resource(R.string.cue_next_set))

    val workoutComplete = Cue(SpeechCue.WORKOUT_COMPLETE, UiText.Resource(R.string.cue_workout_complete))
}
