package com.reti.app.platform

import com.reti.app.audio.RetiSoundSynth
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.PieceType
import com.reti.app.theme.SoundProfile
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.autoreleasepool
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.create

/**
 * iOS low-latency [SoundPlayer] backed by [AVAudioPlayer] fed directly from [RetiSoundSynth]'s
 * shared in-memory RIFF WAV byte buffers — zero disk writes and 100% identical acoustics to Android.
 */
@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosSoundPlayer : SoundPlayer {

    private val maxStreams = 6
    private val activePlayers = ArrayList<AVAudioPlayer>(maxStreams)
    private val wavCache = HashMap<String, NSData>()

    /**
     * AVAudioPlayer.prepareToPlay primes an AudioQueue with dispatch_sync. Doing that on the
     * main thread, inside a UIKit touch, deadlocks the simulator (the audio server waits for
     * the main queue, which is blocked in the touch). All synthesis, cache access, and playback
     * therefore run sequentially on a single dedicated background thread so the board stays fluid.
     */
    private val playbackScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default.limitedParallelism(1),
    )

    init {
        playbackScope.launch {
            runCatching {
                val session = AVAudioSession.sharedInstance()
                session.setCategory(AVAudioSessionCategoryAmbient, error = null)
                session.setActive(true, error = null)
                Unit
            }
        }
    }

    override fun playMove(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        val key = "move_${profile.name.lowercase()}"
        playCue(key, volume = 0.85f) { RetiSoundSynth.synthMove(profile) }
    }

    override fun playCapture(profile: SoundProfile, enabled: Boolean, attackerType: PieceType?) {
        if (!enabled) return
        when {
            profile == SoundProfile.STORYBOOK && attackerType != null -> {
                val key = "fable_fight_${attackerType.name.lowercase()}"
                playCue(key, volume = 0.95f) { RetiSoundSynth.synthFableFight(attackerType) }
            }
            profile == SoundProfile.RONIN && attackerType != null -> {
                val key = "ronin_duel_${attackerType.name.lowercase()}"
                playCue(key, volume = 0.95f) { RetiSoundSynth.synthRoninDuel(attackerType) }
            }
            else -> {
                val key = "cap_${profile.name.lowercase()}"
                playCue(key, volume = 0.95f) { RetiSoundSynth.synthCapture(profile) }
            }
        }
    }

    override fun playCastle(enabled: Boolean) {
        if (!enabled) return
        playCue("castle", volume = 0.85f) { RetiSoundSynth.synthCastleTap() }
    }

    override fun playCheck(enabled: Boolean) {
        if (!enabled) return
        playCue("check", volume = 0.72f) { RetiSoundSynth.synthChime(659.25, 987.77, 0.24) }
    }

    override fun playGameOver(
        isDraw: Boolean,
        enabled: Boolean,
        profile: SoundProfile?,
        isDefeat: Boolean,
        isCheckmate: Boolean,
    ) {
        if (!enabled) return
        val volume = if (isCheckmate) 0.92f else 0.82f
        if (profile != null) {
            val tag = profile.name.lowercase()
            when {
                isDraw -> playCue("end_${tag}_draw", volume) { RetiSoundSynth.synthGameEndCue(profile, kind = 2) }
                isDefeat -> playCue("end_${tag}_loss", volume) { RetiSoundSynth.synthGameEndCue(profile, kind = 1) }
                isCheckmate -> playCue("end_${tag}_checkmate", volume) { RetiSoundSynth.synthCheckmateCue(profile) }
                else -> playCue("end_${tag}_win", volume) { RetiSoundSynth.synthGameEndCue(profile, kind = 0) }
            }
        } else if (isDraw) {
            playCue("draw", volume) { RetiSoundSynth.synthInterval(392.0, 523.25, 0.34) }
        } else {
            playCue("win", volume) { RetiSoundSynth.synthInterval(440.0, 659.25, 0.36) }
        }
    }

    override fun playLowTimeTick(enabled: Boolean) {
        if (!enabled) return
        playCue("low_time", volume = 0.45f) { RetiSoundSynth.synthTap(1150.0, 2300.0, 0.028, noise = 0.10) }
    }

    override fun playCeremony(profile: SoundProfile, isFirst: Boolean, isLast: Boolean, enabled: Boolean) {
        if (!enabled) return
        val tag = profile.name.lowercase()
        when {
            isLast -> playCue("cer_${tag}_last", volume = 0.85f) { RetiSoundSynth.synthCeremonyLastPlace(profile) }
            isFirst -> playCue("cer_${tag}_first", volume = 0.85f) { RetiSoundSynth.synthCeremonyFanfare(profile, isChampion = true) }
            else -> playCue("cer_${tag}_podium", volume = 0.85f) { RetiSoundSynth.synthCeremonyFanfare(profile, isChampion = false) }
        }
    }

    override fun release() {
        playbackScope.launch {
            for (p in activePlayers) {
                runCatching { p.stop() }
            }
            activePlayers.clear()
            wavCache.clear()
            playbackScope.cancel()
        }
    }

    private inline fun playCue(
        key: String,
        volume: Float,
        crossinline synthesize: () -> ShortArray,
    ) {
        playbackScope.launch {
            autoreleasepool {
                runCatching {
                    val data = wavCache.getOrPut(key) {
                        RetiSoundSynth.encodeWavBytes(synthesize()).toNSData()
                    }
                    activePlayers.removeAll { !it.playing }
                    while (activePlayers.size >= maxStreams) {
                        activePlayers.removeAt(0).stop()
                    }
                    val player = AVAudioPlayer(data = data, error = null)
                    player.volume = volume
                    player.prepareToPlay()
                    if (player.play()) {
                        activePlayers.add(player)
                    }
                }
            }
        }
    }

    private fun ByteArray.toNSData(): NSData {
        if (isEmpty()) return NSData()
        return usePinned { pinned ->
            NSData.create(bytes = pinned.addressOf(0), length = size.toULong())
        }
    }
}
