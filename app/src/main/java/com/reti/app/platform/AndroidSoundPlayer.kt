package com.reti.app.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.reti.app.audio.RetiSoundSynth
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.PieceType
import com.reti.app.theme.SoundProfile
import java.io.File
import java.io.FileOutputStream

/**
 * Android low-latency [SoundPlayer] backed by [SoundPool].
 * Writes [RetiSoundSynth]'s shared PCM/WAV cues into app cache once and preloads them.
 */
class AndroidSoundPlayer(context: Context) : SoundPlayer {

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val moveIds = HashMap<SoundProfile, Int>()
    private val captureIds = HashMap<SoundProfile, Int>()
    private val fableFightIds = HashMap<PieceType, Int>()
    private val roninDuelIds = HashMap<PieceType, Int>()
    private val gameEndWinIds = HashMap<SoundProfile, Int>()
    private val gameEndCheckmateIds = HashMap<SoundProfile, Int>()
    private val gameEndLossIds = HashMap<SoundProfile, Int>()
    private val gameEndDrawIds = HashMap<SoundProfile, Int>()
    private val ceremonyFirstIds = HashMap<SoundProfile, Int>()
    private val ceremonyPodiumIds = HashMap<SoundProfile, Int>()
    private val ceremonyLastIds = HashMap<SoundProfile, Int>()
    private var castleId = 0
    private var checkId = 0
    private var winId = 0
    private var drawId = 0
    private var lowTimeId = 0

    init {
        val dir = File(context.cacheDir, RetiSoundSynth.CACHE_VERSION).apply { mkdirs() }
        fun load(name: String, samples: ShortArray): Int {
            val f = File(dir, "$name.wav")
            if (!f.exists() || f.length() < 48L) {
                val wavBytes = RetiSoundSynth.encodeWavBytes(samples)
                FileOutputStream(f).use { it.write(wavBytes) }
            }
            return runCatching { soundPool.load(f.absolutePath, 1) }.getOrDefault(0)
        }

        // Per-set tactile move & capture timbres
        for (profile in SoundProfile.entries) {
            val tag = profile.name.lowercase()
            moveIds[profile] = load("move_$tag", RetiSoundSynth.synthMove(profile))
            val capTag = when (profile) {
                SoundProfile.RONIN -> "cap_ronin_duel"
                SoundProfile.STORYBOOK -> "cap_storybook_fight"
                else -> "cap_$tag"
            }
            captureIds[profile] = load(capTag, RetiSoundSynth.synthCapture(profile))
        }

        // Piece-specific Fable storybook fight & Ronin martial-arts duel soundscapes
        for (pt in PieceType.entries) {
            val tag = pt.name.lowercase()
            fableFightIds[pt] = load("fable_fight_$tag", RetiSoundSynth.synthFableFight(pt))
            roninDuelIds[pt] = load("ronin_duel_$tag", RetiSoundSynth.synthRoninDuel(pt))
        }

        // Per-theme game-end, dramatic checkmate & tournament finale cues
        for (profile in SoundProfile.entries) {
            val tag = profile.name.lowercase()
            gameEndWinIds[profile] = load("end_${tag}_win", RetiSoundSynth.synthGameEndCue(profile, kind = 0))
            gameEndCheckmateIds[profile] = load("end_${tag}_checkmate", RetiSoundSynth.synthCheckmateCue(profile))
            gameEndLossIds[profile] = load("end_${tag}_loss", RetiSoundSynth.synthGameEndCue(profile, kind = 1))
            gameEndDrawIds[profile] = load("end_${tag}_draw", RetiSoundSynth.synthGameEndCue(profile, kind = 2))
            ceremonyFirstIds[profile] = load("cer_${tag}_first", RetiSoundSynth.synthCeremonyFanfare(profile, isChampion = true))
            ceremonyPodiumIds[profile] = load("cer_${tag}_podium", RetiSoundSynth.synthCeremonyFanfare(profile, isChampion = false))
            ceremonyLastIds[profile] = load("cer_${tag}_last", RetiSoundSynth.synthCeremonyLastPlace(profile))
        }

        castleId = load("castle", RetiSoundSynth.synthCastleTap())
        checkId = load("check", RetiSoundSynth.synthChime(659.25, 987.77, 0.24))
        winId = load("win", RetiSoundSynth.synthInterval(440.0, 659.25, 0.36))
        drawId = load("draw", RetiSoundSynth.synthInterval(392.0, 523.25, 0.34))
        lowTimeId = load("low_time", RetiSoundSynth.synthTap(1150.0, 2300.0, 0.028, noise = 0.10))
    }

    override fun playMove(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        playId(moveIds[profile] ?: 0, 0.85f)
    }

    override fun playCapture(profile: SoundProfile, enabled: Boolean, attackerType: PieceType?) {
        if (!enabled) return
        val id = when {
            profile == SoundProfile.STORYBOOK && attackerType != null -> fableFightIds[attackerType] ?: captureIds[profile] ?: 0
            profile == SoundProfile.RONIN && attackerType != null -> roninDuelIds[attackerType] ?: captureIds[profile] ?: 0
            else -> captureIds[profile] ?: 0
        }
        playId(id, 0.95f)
    }

    override fun playCastle(enabled: Boolean) {
        if (!enabled) return
        playId(castleId, 0.85f)
    }

    override fun playCheck(enabled: Boolean) {
        if (!enabled) return
        playId(checkId, 0.72f)
    }

    override fun playGameOver(
        isDraw: Boolean,
        enabled: Boolean,
        profile: SoundProfile?,
        isDefeat: Boolean,
        isCheckmate: Boolean,
    ) {
        if (!enabled) return
        val id = if (profile != null) {
            when {
                isDraw -> gameEndDrawIds[profile] ?: drawId
                isDefeat -> gameEndLossIds[profile] ?: drawId
                isCheckmate -> gameEndCheckmateIds[profile] ?: gameEndWinIds[profile] ?: winId
                else -> gameEndWinIds[profile] ?: winId
            }
        } else {
            if (isDraw) drawId else winId
        }
        playId(id, if (isCheckmate) 0.92f else 0.82f)
    }

    override fun playLowTimeTick(enabled: Boolean) {
        if (!enabled) return
        playId(lowTimeId, 0.45f)
    }

    override fun playCeremony(profile: SoundProfile, isFirst: Boolean, isLast: Boolean, enabled: Boolean) {
        if (!enabled) return
        val id = when {
            isLast -> ceremonyLastIds[profile] ?: 0
            isFirst -> ceremonyFirstIds[profile] ?: 0
            else -> ceremonyPodiumIds[profile] ?: 0
        }
        playId(id, 0.85f)
    }

    override fun release() {
        runCatching { soundPool.release() }
    }

    private fun playId(id: Int, volume: Float) {
        if (id != 0) {
            runCatching { soundPool.play(id, volume, volume, 1, 0, 1.0f) }
        }
    }
}
