package com.reti.app.audio

/** Tactile board haptics paired with piece lifts, drops, captures, duels, checks, and ceremonies. */
interface HapticsController {
    fun onPickup(enabled: Boolean)
    fun onMove(enabled: Boolean)
    fun onCapture(enabled: Boolean)
    fun onFableFight(enabled: Boolean)
    fun onRoninDuel(enabled: Boolean)
    fun onCeremonyTriumph(enabled: Boolean)
    fun onCeremonyLastPlace(enabled: Boolean)
    fun onCheck(enabled: Boolean)
}
