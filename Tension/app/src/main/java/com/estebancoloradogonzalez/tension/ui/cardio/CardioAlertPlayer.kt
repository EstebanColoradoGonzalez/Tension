package com.estebancoloradogonzalez.tension.ui.cardio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import javax.inject.Inject

/** What the alert announces: a change of pace is shorter than the end, to tell them apart. */
enum class CardioAlert(val beeps: Int) {
    PHASE_CHANGE(beeps = 1),
    FINISHED(beeps = 3),
}

/**
 * Sounds and vibrates when the countdown ends (HU-55, CA-55.04) and when the pace of the
 * intervals changes (HU-56, CA-56.07).
 *
 * It does it by itself and not through the notification, so it arrives even with the
 * notifications denied (CA-55.15), and on the alarm stream, so silent mode does not mute it.
 * The music only lowers its volume while it sounds: the audio focus is requested as
 * `MAY_DUCK` and released right after (CA-55.05).
 */
class CardioAlertPlayer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    suspend fun play(alert: CardioAlert) {
        vibrate(alert)
        val audioManager = context.getSystemService<AudioManager>()
        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(ALARM_ATTRIBUTES)
            .build()
        audioManager?.requestAudioFocus(focusRequest)
        try {
            beep(alert)
        } finally {
            audioManager?.abandonAudioFocusRequest(focusRequest)
        }
    }

    private suspend fun beep(alert: CardioAlert) {
        val tone = try {
            ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME)
        } catch (e: RuntimeException) {
            // The audio system may have no track to give. The vibration has already gone out.
            Log.w(TAG, "The alert could not sound", e)
            return
        }
        try {
            repeat(alert.beeps) {
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, BEEP_MILLIS)
                delay(BEEP_PERIOD_MILLIS)
            }
        } finally {
            tone.release()
        }
    }

    private fun vibrate(alert: CardioAlert) {
        val vibrator = context.getSystemService<Vibrator>() ?: return
        val effect = VibrationEffect.createWaveform(vibrationPatternOf(alert), NO_REPEAT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, ALARM_ATTRIBUTES)
        }
    }

    /** One pulse per beep, alternating pause and vibration as the system expects. */
    private fun vibrationPatternOf(alert: CardioAlert): LongArray =
        LongArray(alert.beeps * 2) { position ->
            when {
                position == 0 -> 0L
                position % 2 == 0 -> VIBRATION_PAUSE_MILLIS
                else -> VIBRATION_MILLIS
            }
        }

    private companion object {
        const val TAG = "CardioAlert"
        const val BEEP_MILLIS = 500
        const val BEEP_PERIOD_MILLIS = 800L
        const val NO_REPEAT = -1
        const val VIBRATION_MILLIS = 500L
        const val VIBRATION_PAUSE_MILLIS = 300L
        val ALARM_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }
}
