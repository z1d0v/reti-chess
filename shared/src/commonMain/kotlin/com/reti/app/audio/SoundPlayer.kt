package com.reti.app.audio

import com.reti.app.chess.PieceType
import com.reti.app.theme.SoundProfile

/** Platform low-latency cue player backed by [RetiSoundSynth]'s shared procedural PCM/WAV synthesis. */
interface SoundPlayer {
    fun playMove(profile: SoundProfile, enabled: Boolean)
    fun playCapture(profile: SoundProfile, enabled: Boolean, attackerType: PieceType? = null)
    fun playCastle(enabled: Boolean)
    fun playCheck(enabled: Boolean)
    fun playGameOver(
        isDraw: Boolean,
        enabled: Boolean,
        profile: SoundProfile? = null,
        isDefeat: Boolean = false,
        isCheckmate: Boolean = false,
    )
    fun playLowTimeTick(enabled: Boolean)
    fun playCeremony(profile: SoundProfile, isFirst: Boolean, isLast: Boolean, enabled: Boolean)
    fun release()
}
