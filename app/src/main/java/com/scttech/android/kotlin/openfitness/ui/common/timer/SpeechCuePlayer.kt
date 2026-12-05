package com.scttech.android.kotlin.openfitness.ui.common.timer

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech

/**
 * Speaks short timer cues with the device's text-to-speech engine. The engine starts on the first cue, so a
 * profile that leaves cues off never loads it. A cue spoken while the engine is still starting replaces any
 * earlier one waiting, and plays once it is ready.
 */
class SpeechCuePlayer(private val context: Context) {
    private var engine: TextToSpeech? = null
    private var isReady = false
    private var pending: String? = null

    fun speak(text: String) {
        val tts = engine ?: createEngine().also { engine = it }
        if (isReady) say(tts, text) else pending = text
    }

    private fun createEngine(): TextToSpeech {
        lateinit var tts: TextToSpeech
        tts = TextToSpeech(context) { status ->
            isReady = status == TextToSpeech.SUCCESS
            pending?.takeIf { isReady }?.let { say(tts, it) }
            pending = null
        }
        // Media usage, like the countdown beeps, so one volume control sets both.
        tts.setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        return tts
    }

    private fun say(tts: TextToSpeech, text: String) {
        // Flush, so a cue that runs late (a skipped phase) never delays the one for what is on screen now.
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
    }

    fun release() {
        engine?.stop()
        engine?.shutdown()
        engine = null
        isReady = false
        pending = null
    }

    private companion object {
        const val UTTERANCE_ID = "timer-cue"
    }
}
