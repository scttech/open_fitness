package com.scttech.android.kotlin.openfitness.ui.common.timer

import com.scttech.android.kotlin.openfitness.R
import com.scttech.android.kotlin.openfitness.domain.model.SpeechCue
import com.scttech.android.kotlin.openfitness.ui.common.UiText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TimerCuesTest {

    private val pushUps = TimerPhase(TimerPhaseKind.WORK, UiText.Raw("Push-Up"), seconds = 40)
    private val rest = TimerPhase(TimerPhaseKind.REST, UiText.Resource(R.string.rest), seconds = 20)

    @Test
    fun `a work phase announces the exercise`() {
        assertEquals(Cue(SpeechCue.EXERCISE, UiText.Raw("Push-Up")), TimerCues.phaseStart(pushUps, next = rest))
    }

    @Test
    fun `a rest announces what comes next`() {
        assertEquals(
            Cue(SpeechCue.REST, UiText.Resource(R.string.cue_rest_next, rest.label, pushUps.label)),
            TimerCues.phaseStart(rest, next = pushUps),
        )
    }

    @Test
    fun `a rest with nothing after it announces only the rest`() {
        assertEquals(Cue(SpeechCue.REST, rest.label), TimerCues.phaseStart(rest, next = null))
    }

    @Test
    fun `halfway is called at the midpoint of a work phase`() {
        val cue = TimerCues.tick(20, pushUps, countdownSeconds = 5)!!
        assertEquals(SpeechCue.HALFWAY, cue.kind)
        assertTrue((cue.text as UiText.Resource).id in TimerCues.halfwayCues)
        assertNull(TimerCues.tick(21, pushUps, countdownSeconds = 5))
        assertNull(TimerCues.tick(19, pushUps, countdownSeconds = 5))
    }

    @Test
    fun `the halfway call varies`() {
        val random = Random(seed = 1)
        val cues = List(20) { (TimerCues.tick(20, pushUps, countdownSeconds = 5, random)!!.text as UiText.Resource).id }.toSet()
        assertTrue(cues.size > 1)
    }

    @Test
    fun `almost there is called just before the countdown beeps of a long work phase`() {
        val cue = TimerCues.tick(8, pushUps, countdownSeconds = 5)!!
        assertEquals(SpeechCue.ALMOST_THERE, cue.kind)
        assertTrue((cue.text as UiText.Resource).id in TimerCues.almostThereCues)
        assertNull(TimerCues.tick(7, pushUps, countdownSeconds = 5))
        assertNull(TimerCues.tick(9, pushUps, countdownSeconds = 5))
    }

    @Test
    fun `no almost there call for a shorter work phase`() {
        assertNull(TimerCues.tick(8, pushUps.copy(seconds = 30), countdownSeconds = 5))
    }

    @Test
    fun `no almost there call during a rest`() {
        assertNull(TimerCues.tick(8, rest.copy(seconds = 60), countdownSeconds = 5))
    }

    @Test
    fun `no almost there call when it would crowd the halfway call`() {
        // Halfway at 20 seconds left, almost there would be at 18: too close.
        assertNull(TimerCues.tick(18, pushUps, countdownSeconds = 15))
        // A 60-second interval leaves room: halfway at 30, almost there at 18.
        assertEquals(SpeechCue.ALMOST_THERE, TimerCues.tick(18, pushUps.copy(seconds = 60), countdownSeconds = 15)?.kind)
    }

    @Test
    fun `no halfway call during a rest`() {
        assertNull(TimerCues.tick(10, rest.copy(seconds = 20), countdownSeconds = 5))
    }

    @Test
    fun `no halfway call for a short phase`() {
        assertNull(TimerCues.tick(9, pushUps.copy(seconds = 18), countdownSeconds = 5))
    }

    @Test
    fun `no halfway call when the midpoint falls inside the countdown beeps`() {
        assertNull(TimerCues.tick(10, pushUps.copy(seconds = 20), countdownSeconds = 10))
    }
}
