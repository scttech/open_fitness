package com.scttech.android.kotlin.openfitness.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechCueTest {

    @Test
    fun `cues survive storage`() {
        val cues = setOf(SpeechCue.HALFWAY, SpeechCue.EXERCISE)
        assertEquals("EXERCISE,HALFWAY", SpeechCue.toStorage(cues))
        assertEquals(cues, SpeechCue.fromStorage(SpeechCue.toStorage(cues)))
    }

    @Test
    fun `nothing stored means no cues`() {
        assertEquals(emptySet<SpeechCue>(), SpeechCue.fromStorage(""))
    }

    @Test
    fun `unknown names are dropped`() {
        assertEquals(setOf(SpeechCue.REST), SpeechCue.fromStorage("REST,RETIRED_CUE"))
    }
}
