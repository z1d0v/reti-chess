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
     * the main queue, which is blocked in the touch). Playback therefore always hops to one
     * background thread and returns immediately so the board can recompose.
     */
    private val playbackScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default.limitedParallelism(1),
    )

    init {
        runCatching {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryAmbient, error = null)
            session.setActive(true, error = null)
            Unit
        }
    }

    override fun playMove(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        val key = "move_${profile.name.lowercase()}"
        val data = wavCache.getOrPut(key) { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthMove(profile)).toNSData() }
        playData(data, volume = 0.85f)
    }

    override fun playCapture(profile: SoundProfile, enabled: Boolean, attackerType: PieceType?) {
        if (!enabled) return
        val data = when {
            profile == SoundProfile.STORYBOOK && attackerType != null -> {
                val key = "fable_fight_${attackerType.name.lowercase()}"
                wavCache.getOrPut(key) { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthFableFight(attackerType)).toNSData() }
            }
            profile == SoundProfile.RONIN && attackerType != null -> {
                val key = "ronin_duel_${attackerType.name.lowercase()}"
                wavCache.getOrPut(key) { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthRoninDuel(attackerType)).toNSData() }
            }
            else -> {
                val key = "cap_${profile.name.lowercase()}"
                wavCache.getOrPut(key) { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthCapture(profile)).toNSData() }
            }
        }
        playData(data, volume = 0.95f)
    }

    override fun playCastle(enabled: Boolean) {
        if (!enabled) return
        val data = wavCache.getOrPut("castle") { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthCastleTap()).toNSData() }
        playData(data, volume = 0.85f)
    }

    override fun playCheck(enabled: Boolean) {
        if (!enabled) return
        val data = wavCache.getOrPut("check") { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthChime(659.25, 987.77, 0.24)).toNSData() }
        playData(data, volume = 0.72f)
    }

    override fun playGameOver(
        isDraw: Boolean,
        enabled: Boolean,
        profile: SoundProfile?,
        isDefeat: Boolean,
        isCheckmate: Boolean,
    ) {
        if (!enabled) return
        val data = if (profile != null) {
            val tag = profile.name.lowercase()
            when {
                isDraw -> wavCache.getOrPut("end_${tag}_draw") {
                    RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthGameEndCue(profile, kind = 2)).toNSData()
                }
                isDefeat -> wavCache.getOrPut("end_${tag}_loss") {
                    RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthGameEndCue(profile, kind = 1)).toNSData()
                }
                isCheckmate -> wavCache.getOrPut("end_${tag}_checkmate") {
                    RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthCheckmateCue(profile)).toNSData()
                }
                else -> wavCache.getOrPut("end_${tag}_win") {
                    RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthGameEndCue(profile, kind = 0)).toNSData()
                }
            }
        } else if (isDraw) {
            wavCache.getOrPut("draw") { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthInterval(392.0, 523.25, 0.34)).toNSData() }
        } else {
            wavCache.getOrPut("win") { RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthInterval(440.0, 659.25, 0.36)).toNSData() }
        }
        playData(data, volume = if (isCheckmate) 0.92f else 0.82f)
    }

    override fun playLowTimeTick(enabled: Boolean) {
        if (!enabled) return
        val data = wavCache.getOrPut("low_time") {
            RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthTap(1150.0, 2300.0, 0.028, noise = 0.10)).toNSData()
        }
        playData(data, volume = 0.45f)
    }

    override fun playCeremony(profile: SoundProfile, isFirst: Boolean, isLast: Boolean, enabled: Boolean) {
        if (!enabled) return
        val tag = profile.name.lowercase()
        val data = when {
            isLast -> wavCache.getOrPut("cer_${tag}_last") {
                RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthCeremonyLastPlace(profile)).toNSData()
            }
            isFirst -> wavCache.getOrPut("cer_${tag}_first") {
                RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthCeremonyFanfare(profile, isChampion = true)).toNSData()
            }
            else -> wavCache.getOrPut("cer_${tag}_podium") {
                RetiSoundSynth.encodeWavBytes(RetiSoundSynth.synthCeremonyFanfare(profile, isChampion = false)).toNSData()
            }
        }
        playData(data, volume = 0.85f)
    }

    override fun release() {
        wavCache.clear()
        playbackScope.launch {
            for (p in activePlayers) {
                runCatching { p.stop() }
            }
            activePlayers.clear()
        }
    }

    private fun playData(data: NSData, volume: Float) {
        playbackScope.launch {
            autoreleasepool {
                runCatching {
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
