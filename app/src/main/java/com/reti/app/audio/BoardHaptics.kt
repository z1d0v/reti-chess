package com.reti.app.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Tactile board haptics paired with piece lifts, drops, captures, fights, and checks. */
class BoardHaptics(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun onPickup(enabled: Boolean) {
        if (!enabled) return
        tick(durationMs = 10L, amplitude = 48)
    }

    fun onMove(enabled: Boolean) {
        if (!enabled) return
        tick(durationMs = 16L, amplitude = 85)
    }

    fun onCapture(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 18L, 26L, 24L),
                intArrayOf(0, 90, 0, 145),
                -1,
            )
            v.vibrate(effect)
        }
    }

    fun onFableFight(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            // Playful rapid comic scuffle taps followed by a final pop!
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 14L, 55L, 16L, 55L, 18L, 70L, 28L),
                intArrayOf(0, 75, 0, 95, 0, 115, 0, 160),
                -1,
            )
            v.vibrate(effect)
        }
    }

    fun onRoninDuel(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            // Synced to 1,250 ms martial-arts & katana duel: unsheathe -> parry -> counter -> decisive strike!
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 14L, 310L, 26L, 270L, 28L, 175L, 52L),
                intArrayOf(0, 65, 0, 145, 0, 165, 0, 235),
                -1,
            )
            v.vibrate(effect)
        }
    }

    fun onCeremonyTriumph(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 22L, 140L, 26L, 140L, 32L, 140L, 65L),
                intArrayOf(0, 95, 0, 130, 0, 170, 0, 240),
                -1,
            )
            v.vibrate(effect)
        }
    }

    fun onCeremonyLastPlace(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 20L, 190L, 18L, 190L, 35L),
                intArrayOf(0, 85, 0, 65, 0, 110),
                -1,
            )
            v.vibrate(effect)
        }
    }

    fun onCheck(enabled: Boolean) {
        if (!enabled) return
        val v = vibrator ?: return
        runCatching {
            val effect = VibrationEffect.createWaveform(
                longArrayOf(0L, 24L, 45L, 24L),
                intArrayOf(0, 130, 0, 130),
                -1,
            )
            v.vibrate(effect)
        }
    }

    private fun tick(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching {
            v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
        }
    }
}
