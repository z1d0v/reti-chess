package com.reti.app.platform

import com.reti.app.audio.HapticsController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle
import platform.UIKit.UINotificationFeedbackGenerator
import platform.UIKit.UINotificationFeedbackType

/** iOS Taptic Engine implementation of [HapticsController] synced to Reti's board and duel cadences. */
class IosHapticsController : HapticsController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val lightImpact = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleLight)
    private val mediumImpact = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium)
    private val heavyImpact = UIImpactFeedbackGenerator(UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy)
    private val notification = UINotificationFeedbackGenerator()

    override fun onPickup(enabled: Boolean) {
        if (!enabled) return
        lightImpact.impactOccurred()
    }

    override fun onMove(enabled: Boolean) {
        if (!enabled) return
        mediumImpact.impactOccurred()
    }

    override fun onCapture(enabled: Boolean) {
        if (!enabled) return
        scheduleSequence(
            0L to mediumImpact,
            45L to heavyImpact,
        )
    }

    override fun onFableFight(enabled: Boolean) {
        if (!enabled) return
        scheduleSequence(
            0L to lightImpact,
            70L to mediumImpact,
            140L to mediumImpact,
            230L to heavyImpact,
        )
    }

    override fun onRoninDuel(enabled: Boolean) {
        if (!enabled) return
        scheduleSequence(
            0L to lightImpact,
            325L to mediumImpact,
            620L to mediumImpact,
            825L to heavyImpact,
        )
    }

    override fun onCeremonyTriumph(enabled: Boolean) {
        if (!enabled) return
        scope.launch {
            mediumImpact.impactOccurred()
            delay(160L)
            mediumImpact.impactOccurred()
            delay(170L)
            heavyImpact.impactOccurred()
            delay(170L)
            notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeSuccess)
        }
    }

    override fun onCeremonyLastPlace(enabled: Boolean) {
        if (!enabled) return
        scheduleSequence(
            0L to mediumImpact,
            210L to lightImpact,
            420L to mediumImpact,
        )
    }

    override fun onCheck(enabled: Boolean) {
        if (!enabled) return
        notification.notificationOccurred(UINotificationFeedbackType.UINotificationFeedbackTypeWarning)
    }

    fun dispose() {
        scope.cancel()
    }

    private fun scheduleSequence(vararg steps: Pair<Long, UIImpactFeedbackGenerator>) {
        scope.launch {
            var elapsed = 0L
            for ((atMs, generator) in steps) {
                val wait = (atMs - elapsed).coerceAtLeast(0L)
                if (wait > 0L) delay(wait)
                elapsed = atMs
                generator.impactOccurred()
            }
        }
    }
}
