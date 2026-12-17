package ec.edu.epn.laberintoloco.sensores

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Vibración y sonidos cortos (sin archivos de audio, usa ToneGenerator). */
class Feedback(context: Context) {

    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private val tone: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 60)
    } catch (e: RuntimeException) {
        null
    }

    private fun vibrate(ms: Long, amplitude: Int = VibrationEffect.DEFAULT_AMPLITUDE) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val amp = if (amplitude == VibrationEffect.DEFAULT_AMPLITUDE || !v.hasAmplitudeControl()) {
            VibrationEffect.DEFAULT_AMPLITUDE
        } else {
            amplitude.coerceIn(1, 255)
        }
        v.vibrate(VibrationEffect.createOneShot(ms, amp))
    }

    private fun pattern(timings: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        v.vibrate(VibrationEffect.createWaveform(timings, -1))
    }

    private fun beep(type: Int, ms: Int) {
        tone?.startTone(type, ms)
    }

    fun bump(strength: Float) = vibrate(15L + (strength * 25).toLong(), (60 + strength * 195).toInt())

    fun star() {
        vibrate(25)
        beep(ToneGenerator.TONE_PROP_BEEP, 90)
    }

    fun jump() {
        vibrate(35)
        beep(ToneGenerator.TONE_PROP_ACK, 120)
    }

    fun fall() {
        pattern(longArrayOf(0, 90, 60, 220))
        beep(ToneGenerator.TONE_PROP_NACK, 350)
    }

    fun win() {
        pattern(longArrayOf(0, 60, 60, 60, 60, 200))
        beep(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 600)
    }

    fun tap() = vibrate(20)

    fun release() {
        tone?.release()
    }
}
