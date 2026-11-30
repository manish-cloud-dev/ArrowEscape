package com.example.arrowescape.audio

import android.media.AudioManager
import android.media.ToneGenerator

class SoundEffects {
    private val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (e: Exception) {
        null
    }

    fun playTap() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
    }

    fun playEscape() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_ACK, 110)
    }

    fun playBlocked() {
        toneGenerator?.startTone(ToneGenerator.TONE_PROP_NACK, 130)
    }

    fun playWin() {
        toneGenerator?.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 250)
    }

    fun release() {
        toneGenerator?.release()
    }
}
