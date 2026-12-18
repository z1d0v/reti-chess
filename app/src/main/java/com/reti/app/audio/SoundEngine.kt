package com.reti.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.reti.app.chess.PieceType
import com.reti.app.theme.SoundProfile
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-dependency procedural acoustic engine.
 *
 * Pre-synthesizes short 16-bit mono PCM WAV cues into cache once and loads them into
 * a low-latency [SoundPool]. Each of Reti's five tables has its own tactile material timbre
 * (slate, hinoki woodblock, heirloom hardwood, Ronin steel, and storybook pop), plus
 * piece-specific combat cues, game-end chords, and tournament finale fanfares.
 */
class SoundEngine(context: Context) {

    private val sampleRate = 22_050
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
        val dir = File(context.cacheDir, "reti_sfx_v10").apply { mkdirs() }
        fun load(name: String, samples: ShortArray): Int {
            val f = File(dir, "$name.wav")
            if (!f.exists() || f.length() < 48L) {
                writeWav(f, samples)
            }
            return runCatching { soundPool.load(f.absolutePath, 1) }.getOrDefault(0)
        }

        // Per-set tactile move & capture timbres
        moveIds[SoundProfile.SLATE] = load("move_slate", synthTap(640.0, 1450.0, 0.048, noise = 0.25))
        captureIds[SoundProfile.SLATE] = load("cap_slate", synthDoubleStrike(480.0, 1180.0, 0.085, gapSec = 0.022))

        moveIds[SoundProfile.WOODBLOCK] = load("move_woodblock", synthTap(540.0, 1180.0, 0.068, noise = 0.14))
        captureIds[SoundProfile.WOODBLOCK] = load("cap_woodblock", synthDoubleStrike(440.0, 980.0, 0.095, gapSec = 0.026))

        moveIds[SoundProfile.HARDWOOD] = load("move_hardwood", synthTap(215.0, 620.0, 0.082, noise = 0.18))
        captureIds[SoundProfile.HARDWOOD] = load("cap_hardwood", synthDoubleStrike(185.0, 560.0, 0.115, gapSec = 0.028))

        moveIds[SoundProfile.RONIN] = load("move_ronin", synthTap(310.0, 1280.0, 0.070, noise = 0.20))
        captureIds[SoundProfile.RONIN] = load("cap_ronin_duel", synthRoninDuel(PieceType.PAWN))

        moveIds[SoundProfile.STORYBOOK] = load("move_storybook", synthToyPop(340.0, 560.0, 0.065))
        captureIds[SoundProfile.STORYBOOK] = load("cap_storybook_fight", synthFableFight(PieceType.PAWN))

        // Piece-specific Fable storybook fight & Ronin martial-arts duel soundscapes!
        for (pt in PieceType.entries) {
            val tag = pt.name.lowercase()
            fableFightIds[pt] = load("fable_fight_$tag", synthFableFight(pt))
            roninDuelIds[pt] = load("ronin_duel_$tag", synthRoninDuel(pt))
        }

        // Per-theme game-end, dramatic checkmate & tournament finale cues
        for (profile in SoundProfile.entries) {
            val tag = profile.name.lowercase()
            gameEndWinIds[profile] = load("end_${tag}_win", synthGameEndCue(profile, kind = 0))
            gameEndCheckmateIds[profile] = load("end_${tag}_checkmate", synthCheckmateCue(profile))
            gameEndLossIds[profile] = load("end_${tag}_loss", synthGameEndCue(profile, kind = 1))
            gameEndDrawIds[profile] = load("end_${tag}_draw", synthGameEndCue(profile, kind = 2))
            ceremonyFirstIds[profile] = load("cer_${tag}_first", synthCeremonyFanfare(profile, isChampion = true))
            ceremonyPodiumIds[profile] = load("cer_${tag}_podium", synthCeremonyFanfare(profile, isChampion = false))
            ceremonyLastIds[profile] = load("cer_${tag}_last", synthCeremonyLastPlace(profile))
        }

        castleId = load("castle", synthCastleTap())
        checkId = load("check", synthChime(659.25, 987.77, 0.24))
        winId = load("win", synthInterval(440.0, 659.25, 0.36))
        drawId = load("draw", synthInterval(392.0, 523.25, 0.34))
        lowTimeId = load("low_time", synthTap(1150.0, 2300.0, 0.028, noise = 0.10))
    }

    fun playMove(profile: SoundProfile, enabled: Boolean) {
        if (!enabled) return
        playId(moveIds[profile] ?: 0, 0.85f)
    }

    fun playCapture(profile: SoundProfile, enabled: Boolean, attackerType: PieceType? = null) {
        if (!enabled) return
        val id = when {
            profile == SoundProfile.STORYBOOK && attackerType != null -> fableFightIds[attackerType] ?: captureIds[profile] ?: 0
            profile == SoundProfile.RONIN && attackerType != null -> roninDuelIds[attackerType] ?: captureIds[profile] ?: 0
            else -> captureIds[profile] ?: 0
        }
        playId(id, 0.95f)
    }

    fun playCastle(enabled: Boolean) {
        if (!enabled) return
        playId(castleId, 0.85f)
    }

    fun playCheck(enabled: Boolean) {
        if (!enabled) return
        playId(checkId, 0.72f)
    }

    fun playGameOver(
        isDraw: Boolean,
        enabled: Boolean,
        profile: SoundProfile? = null,
        isDefeat: Boolean = false,
        isCheckmate: Boolean = false,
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

    fun playLowTimeTick(enabled: Boolean) {
        if (!enabled) return
        playId(lowTimeId, 0.45f)
    }

    fun playCeremony(profile: SoundProfile, isFirst: Boolean, isLast: Boolean, enabled: Boolean) {
        if (!enabled) return
        val id = when {
            isLast -> ceremonyLastIds[profile] ?: 0
            isFirst -> ceremonyFirstIds[profile] ?: 0
            else -> ceremonyPodiumIds[profile] ?: 0
        }
        playId(id, 0.85f)
    }

    fun release() {
        runCatching { soundPool.release() }
    }

    private fun playId(id: Int, volume: Float) {
        if (id != 0) {
            runCatching { soundPool.play(id, volume, volume, 1, 0, 1.0f) }
        }
    }

    private fun synthTap(f1: Double, f2: Double, durSec: Double, noise: Double): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(f1.toInt() * 31 + f2.toInt())
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * (6.2 / durSec))
            val clickEnv = exp(-t * 140.0)
            val body = 0.65 * sin(2.0 * PI * f1 * t) + 0.35 * sin(2.0 * PI * f2 * t) * exp(-t * 45.0)
            val nVal = (rng.nextDouble() * 2.0 - 1.0) * noise * clickEnv
            val sample = ((body * env + nVal) * 0.78).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthDoubleStrike(f1: Double, f2: Double, durSec: Double, gapSec: Double): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val gap = (sampleRate * gapSec).toInt()
        val out = ShortArray(n)
        val rng = Random(f1.toInt() * 17)
        for (i in 0 until n) {
            val t1 = i.toDouble() / sampleRate
            val e1 = exp(-t1 * 85.0)
            var v = (0.55 * sin(2.0 * PI * f2 * t1) + (rng.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-t1 * 160.0)) * e1
            if (i >= gap) {
                val t2 = (i - gap).toDouble() / sampleRate
                val e2 = exp(-t2 * 52.0)
                v += (0.72 * sin(2.0 * PI * f1 * t2) + 0.30 * sin(2.0 * PI * f2 * 0.85 * t2) * exp(-t2 * 90.0)) * e2
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.82).toInt().toShort()
        }
        return out
    }

    private fun synthCastleTap(): ShortArray {
        val tap1 = synthTap(300.0, 820.0, 0.065, 0.22)
        val tap2 = synthTap(360.0, 940.0, 0.065, 0.20)
        val gap = (sampleRate * 0.095).toInt()
        val out = ShortArray(gap + tap2.size)
        for (i in tap1.indices) {
            if (i < out.size) out[i] = tap1[i]
        }
        for (i in tap2.indices) {
            val mixed = out[gap + i].toInt() + tap2[i].toInt()
            out[gap + i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }

    private fun synthToyPop(fStart: Double, fEnd: Double, durSec: Double): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val u = i.toDouble() / n
            val freq = fStart + (fEnd - fStart) * (1.0 - (1.0 - u) * (1.0 - u))
            phase += 2.0 * PI * freq / sampleRate
            val env = sin(PI * u) * exp(-u * 2.6)
            val s = (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2) * env
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.82).toInt().toShort()
        }
        return out
    }

    /** Piece-specific ~640 ms storybook capture acoustics for Fable. */
    private fun synthFableFight(type: PieceType): ShortArray {
        val durSec = 0.64
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(2026 + type.ordinal * 37)

        fun addPulse(startSec: Double, lenSec: Double, fStart: Double, fEnd: Double, amp: Double, noiseAmp: Double) {
            val s0 = (startSec * sampleRate).toInt()
            val len = (lenSec * sampleRate).toInt()
            var ph = 0.0
            for (k in 0 until len) {
                val idx = s0 + k
                if (idx !in 0 until n) break
                val u = k.toDouble() / len
                val freq = fStart + (fEnd - fStart) * u
                ph += 2.0 * PI * freq / sampleRate
                val env = exp(-u * 4.2) * sin(PI * u.coerceAtMost(0.99))
                val v = (sin(ph) * amp + (rng.nextDouble() * 2.0 - 1.0) * noiseAmp) * env
                val mixed = out[idx].toInt() + (v * Short.MAX_VALUE).toInt()
                out[idx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        when (type) {
            PieceType.PAWN -> {
                // Brisk hops + crisp wooden buckler shield-bash bonk!
                addPulse(0.02, 0.08, 300.0, 480.0, 0.36, 0.10)
                addPulse(0.11, 0.08, 340.0, 520.0, 0.38, 0.10)
                addPulse(0.24, 0.14, 480.0, 210.0, 0.68, 0.28)
                addPulse(0.42, 0.18, 380.0, 740.0, 0.56, 0.05)
            }
            PieceType.ROOK -> {
                // Rising jump -> meteoric falling slide whistle -> booming seismic earthquake stomp!
                addPulse(0.02, 0.14, 280.0, 620.0, 0.34, 0.05)
                addPulse(0.18, 0.12, 560.0, 140.0, 0.42, 0.12)
                addPulse(0.29, 0.28, 128.0, 46.0, 0.88, 0.32)
                addPulse(0.36, 0.16, 220.0, 95.0, 0.45, 0.18)
            }
            PieceType.KNIGHT -> {
                // Playful 360° somersault boing + snappy double-hoof kick pop!
                addPulse(0.03, 0.16, 260.0, 680.0, 0.46, 0.06)
                addPulse(0.24, 0.11, 520.0, 260.0, 0.62, 0.24)
                addPulse(0.34, 0.11, 580.0, 310.0, 0.64, 0.22)
                addPulse(0.46, 0.16, 420.0, 880.0, 0.52, 0.05)
            }
            PieceType.BISHOP -> {
                // Shimmering wizard wand glissando sparkles + fairy mist poof!
                addPulse(0.04, 0.12, 660.0, 988.0, 0.44, 0.03)
                addPulse(0.14, 0.12, 880.0, 1318.0, 0.48, 0.04)
                addPulse(0.24, 0.16, 1175.0, 1760.0, 0.52, 0.06)
                addPulse(0.38, 0.22, 520.0, 1046.0, 0.42, 0.14)
            }
            PieceType.QUEEN -> {
                // Twin silk-ribbon chime whirl + prism sparkle burst!
                addPulse(0.03, 0.15, 523.0, 784.0, 0.42, 0.05)
                addPulse(0.18, 0.16, 784.0, 1175.0, 0.50, 0.06)
                addPulse(0.32, 0.18, 1046.0, 1568.0, 0.55, 0.05)
                addPulse(0.46, 0.16, 1318.0, 1760.0, 0.42, 0.03)
            }
            PieceType.KING -> {
                // Stately stride + booming royal scepter slam + golden decree chime!
                addPulse(0.03, 0.10, 220.0, 260.0, 0.44, 0.12)
                addPulse(0.15, 0.10, 240.0, 280.0, 0.46, 0.12)
                addPulse(0.27, 0.24, 185.0, 72.0, 0.80, 0.26)
                addPulse(0.34, 0.28, 523.0, 784.0, 0.52, 0.04)
            }
        }
        return out
    }

    /** Piece-specific ~1,800 ms cinematic manga duel acoustics for Ronin (synced to 1,850 ms cut-in). */
    private fun synthRoninDuel(type: PieceType): ShortArray {
        val durSec = 1.80
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(1921 + type.ordinal * 53)

        fun mix(idx: Int, v: Double) {
            if (idx !in 0 until n) return
            val m = out[idx].toInt() + (v * Short.MAX_VALUE).toInt()
            out[idx] = m.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        fun addUnsheathe(startSec: Double, lenSec: Double, fStart: Double = 1400.0) {
            val d0 = (startSec * sampleRate).toInt()
            val dLen = (lenSec * sampleRate).toInt()
            for (k in 0 until dLen) {
                val u = k.toDouble() / dLen
                val env = sin(PI * u) * exp(-u * 1.4) * 0.40
                val f = fStart + 1850.0 * u
                val s = sin(2.0 * PI * f * k / sampleRate) * 0.55 +
                    sin(2.0 * PI * (f * 1.53) * k / sampleRate) * 0.25 +
                    (rng.nextDouble() * 2.0 - 1.0) * 0.30
                mix(d0 + k, s * env)
            }
        }

        fun addSteelParry(startSec: Double, baseFreq: Double, amp: Double, lenSec: Double) {
            val s0 = (startSec * sampleRate).toInt()
            val len = (lenSec * sampleRate).toInt()
            for (k in 0 until len) {
                val t = k.toDouble() / sampleRate
                val env = exp(-t * (6.2 / lenSec))
                val spark = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 135.0) * 0.52
                val steel = 0.42 * sin(2.0 * PI * baseFreq * t) +
                    0.34 * sin(2.0 * PI * (baseFreq * 1.49) * t) +
                    0.26 * sin(2.0 * PI * (baseFreq * 2.38) * t) * exp(-t * 14.0) +
                    0.20 * sin(2.0 * PI * (baseFreq * 3.41) * t) * exp(-t * 24.0)
                mix(s0 + k, (steel * 0.76 + spark) * env * amp)
            }
        }

        fun addAirSlash(startSec: Double, lenSec: Double, amp: Double, pitchMul: Double = 1.0) {
            val s0 = (startSec * sampleRate).toInt()
            val len = (lenSec * sampleRate).toInt()
            for (k in 0 until len) {
                val u = k.toDouble() / len
                val env = sin(PI * u) * amp
                val f = (240.0 + 540.0 * sin(PI * u)) * pitchMul
                val v = sin(2.0 * PI * f * k / sampleRate) * 0.35 + (rng.nextDouble() * 2.0 - 1.0) * 0.65
                mix(s0 + k, v * env)
            }
        }

        fun addTaikoOrGong(startSec: Double, lenSec: Double, fTop: Double, fFloor: Double, amp: Double) {
            val b0 = (startSec * sampleRate).toInt()
            val bLen = (lenSec * sampleRate).toInt()
            var ph = 0.0
            for (k in 0 until bLen) {
                val t = k.toDouble() / sampleRate
                val freq = fTop * exp(-t * 4.5) + fFloor
                ph += 2.0 * PI * freq / sampleRate
                val env = exp(-t * (5.8 / lenSec.coerceAtLeast(0.2)))
                mix(b0 + k, (sin(ph) * 0.8 + sin(ph * 1.62) * 0.2) * env * amp)
            }
        }

        // Synced directly to each Feudal Japanese archetype's completely unique 1,850 ms fight style!
        when (type) {
            PieceType.PAWN -> {
                // Authentic Aikidō: serene hakama step -> circular tenkan Ki wind-flow -> crisp tatami ukemi mat slap & harmonic chime!
                addAirSlash(0.32, 0.22, 0.34, 1.25) // light off-line step
                addAirSlash(0.58, 0.44, 0.48, 0.92) // sweeping circular tenkan Ki flow
                addTaikoOrGong(1.14, 0.24, 240.0, 96.0, 0.66) // crisp hollow tatami mat ukemi slap!
                addSteelParry(1.18, 660.0, 0.24, 0.42) // calm zanshin resonance
            }
            PieceType.KNIGHT -> {
                // Mounted Cavalry Charge: rapid galloping warhorse hoofbeats -> supersonic Yari lance pierce & rear!
                for (hStep in 0 until 5) {
                    addTaikoOrGong(0.14 + hStep * 0.16, 0.10, 195.0, 72.0, 0.52 + hStep * 0.05)
                }
                addAirSlash(0.76, 0.26, 0.60, 1.40) // drilling spear wind-cone!
                addSteelParry(1.00, 1560.0, 0.86, 0.48) // supersonic lance impale!
                addTaikoOrGong(1.00, 0.52, 138.0, 46.0, 0.84)
            }
            PieceType.BISHOP -> {
                // Levitating Onmyōji: 6 fluttering paper-talisman chimes -> towering emerald spirit-lightning pillar!
                for (tStep in 0 until 5) {
                    addSteelParry(0.38 + tStep * 0.10, 1320.0 + tStep * 140.0, 0.34, 0.16)
                }
                addAirSlash(0.92, 0.46, 0.62, 1.65) // heavenly beam roar!
                addTaikoOrGong(0.94, 0.72, 340.0, 148.0, 0.88) // resonant sacred spirit gong!
                addSteelParry(0.94, 988.0, 0.55, 0.62)
            }
            PieceType.ROOK -> {
                // Siege Titan: two massive heavyweight footsteps -> sky-leap -> vertical meteor Kanabō earthquake crater!
                addTaikoOrGong(0.20, 0.22, 108.0, 36.0, 0.74) // THUD 1
                addTaikoOrGong(0.52, 0.22, 104.0, 34.0, 0.78) // THUD 2
                addSteelParry(0.64, 720.0, 0.54, 0.18) // sparks glancing off iron armor
                addAirSlash(0.84, 0.20, 0.58, 0.52)
                addSteelParry(1.04, 580.0, 0.84, 0.44)
                addTaikoOrGong(1.03, 0.68, 114.0, 30.0, 0.96) // colossal earthquake crater smash!
            }
            PieceType.QUEEN -> {
                // Moonlit Crimson Lotus Dance: koto shimmer -> sweeping silk-blade arcs -> twin-katana sheath click -> lotus bloom gong!
                addSteelParry(0.14, 1568.0, 0.34, 0.24) // crisp high flourish chime
                addAirSlash(0.46, 0.28, 0.48, 1.38)     // soaring ribbon orbit 1
                addAirSlash(0.74, 0.26, 0.52, 1.52)     // soaring ribbon orbit 2
                addSteelParry(1.04, 1860.0, 0.72, 0.20) // Eclipse impact crescent
                addSteelParry(1.18, 2120.0, 0.54, 0.16) // twin-blade synchronized sheath click!
                addTaikoOrGong(1.26, 0.54, 293.66, 98.0, 0.80) // blooming crimson lotus gong!
                addSteelParry(1.28, 1318.5, 0.50, 0.48) // sparkling petal bloom shimmer
            }
            PieceType.KING -> {
                // Supreme Shogun: slow gathering thunder & Ōdachi draw -> ONE monumental horizon-splitting gong & cleave!
                addTaikoOrGong(0.14, 0.56, 86.0, 34.0, 0.52) // gathering storm rumble
                addUnsheathe(0.42, 0.34, 980.0) // slow regal Ōdachi draw
                addAirSlash(0.92, 0.22, 0.62, 0.74)
                addSteelParry(1.02, 1280.0, 0.88, 0.64) // horizon-splitting single cleave!
                addTaikoOrGong(1.00, 0.74, 152.0, 38.0, 0.96) // sovereign dragon gong!
            }
        }
        return out
    }

    /** Dramatic ~1.85 s cinematic Checkmate fanfare (synced to 4.2 s Checkmate climax). */
    private fun synthCheckmateCue(profile: SoundProfile): ShortArray {
        val durSec = 1.85
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(4219 + profile.ordinal * 41)

        fun mix(idx: Int, v: Double) {
            if (idx !in 0 until n) return
            val m = out[idx].toInt() + (v * Short.MAX_VALUE).toInt()
            out[idx] = m.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        // Dramatic opening low percussion/gong swell + decisive impact strike at ~0.55s!
        val strikeAt = if (profile == SoundProfile.RONIN) 0.58 else 0.14
        val b0 = (strikeAt * sampleRate).toInt()
        var ph = 0.0
        for (k in 0 until (0.85 * sampleRate).toInt()) {
            val t = k.toDouble() / sampleRate
            val f = 148.0 * exp(-t * 3.6) + 42.0
            ph += 2.0 * PI * f / sampleRate
            val env = (t / 0.008).coerceAtMost(1.0) * exp(-t * 3.8)
            mix(b0 + k, (sin(ph) * 0.75 + sin(ph * 1.5) * 0.25) * env * 0.65)
        }
        if (profile == SoundProfile.RONIN) {
            // Razor samurai unsheathe & cross-slash clang right into the checkmate impact!
            for (k in 0 until (0.34 * sampleRate).toInt()) {
                val t = k.toDouble() / sampleRate
                val env = exp(-t * 8.5)
                val v = (0.45 * sin(2.0 * PI * 1480.0 * t) + 0.35 * sin(2.0 * PI * 2220.0 * t) + (rng.nextDouble() * 2.0 - 1.0) * 0.35 * exp(-t * 60.0)) * env * 0.58
                mix((0.55 * sampleRate).toInt() + k, v)
            }
        }

        // Grand 4-note resonant theme-voiced triumph chord!
        val notes = when (profile) {
            SoundProfile.WOODBLOCK, SoundProfile.RONIN -> doubleArrayOf(293.66, 392.00, 440.00, 587.33)
            SoundProfile.STORYBOOK -> doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            else -> doubleArrayOf(392.00, 493.88, 587.33, 783.99)
        }
        val baseStart = if (profile == SoundProfile.RONIN) 0.62 else 0.18
        for ((idx, freq) in notes.withIndex()) {
            val s0 = ((baseStart + idx * 0.16) * sampleRate).toInt()
            val len = ((if (idx == notes.lastIndex) 0.95 else 0.45) * sampleRate).toInt()
            val decay = if (idx == notes.lastIndex) 2.2 else 4.8
            for (k in 0 until len) {
                val t = k.toDouble() / sampleRate
                val env = (t / 0.015).coerceAtMost(1.0) * exp(-t * decay)
                val v = (0.68 * sin(2.0 * PI * freq * t) + 0.32 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 3.8)) * env * 0.44
                mix(s0 + k, v)
            }
        }
        return out
    }

    /** Theme-voiced end-of-game chord (~0.92 s): kind 0 = Victory, 1 = Defeat, 2 = Draw. */
    private fun synthGameEndCue(profile: SoundProfile, kind: Int): ShortArray {
        val durSec = 0.94
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        val notes = when (kind) {
            0 -> when (profile) {
                SoundProfile.WOODBLOCK, SoundProfile.RONIN -> doubleArrayOf(293.66, 392.00, 587.33)
                SoundProfile.STORYBOOK -> doubleArrayOf(523.25, 659.25, 1046.50)
                else -> doubleArrayOf(392.00, 493.88, 783.99)
            }
            1 -> when (profile) {
                SoundProfile.WOODBLOCK, SoundProfile.RONIN -> doubleArrayOf(329.63, 293.66, 220.00)
                SoundProfile.STORYBOOK -> doubleArrayOf(440.00, 392.00, 329.63)
                else -> doubleArrayOf(392.00, 349.23, 261.63)
            }
            else -> doubleArrayOf(392.00, 440.00, 523.25)
        }
        val harmonic = when (profile) {
            SoundProfile.RONIN -> 0.36
            SoundProfile.SLATE -> 0.20
            else -> 0.28
        }
        for ((idx, freq) in notes.withIndex()) {
            val s0 = (idx * 0.14 * sampleRate).toInt()
            val len = ((if (idx == notes.lastIndex) 0.56 else 0.32) * sampleRate).toInt()
            val decay = if (idx == notes.lastIndex) 3.4 else 6.5
            for (k in 0 until len) {
                val pos = s0 + k
                if (pos >= n) break
                val t = k.toDouble() / sampleRate
                val env = (t / 0.012).coerceAtMost(1.0) * exp(-t * decay)
                val v = (0.70 * sin(2.0 * PI * freq * t) + harmonic * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.5)) * env * 0.48
                val mixed = out[pos].toInt() + (v * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        if (profile == SoundProfile.RONIN && kind == 0) {
            // Subtle crisp dojo taiko accent on Ronin victory!
            val b0 = (0.28 * sampleRate).toInt()
            var ph = 0.0
            for (k in 0 until (0.36 * sampleRate).toInt()) {
                val pos = b0 + k
                if (pos >= n) break
                val t = k.toDouble() / sampleRate
                ph += 2.0 * PI * (124.0 * exp(-t * 4.6) + 46.0) / sampleRate
                val mixed = out[pos].toInt() + (sin(ph) * exp(-t * 7.2) * 0.48 * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    /** Theme-voiced ascending triumph or podium fanfare (~1.35 s for 1st, ~1.05 s for 2nd/3rd). */
    private fun synthCeremonyFanfare(profile: SoundProfile, isChampion: Boolean): ShortArray {
        val durSec = if (isChampion) 1.45 else 1.10
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        // Each table gets its own signature musical scale & harmonic timbre!
        val notes = when (profile) {
            SoundProfile.WOODBLOCK, SoundProfile.RONIN ->
                // Japanese pentatonic (Yo scale: D, E, G, A, D5)
                if (isChampion) doubleArrayOf(293.66, 329.63, 392.00, 440.00, 587.33)
                else doubleArrayOf(293.66, 392.00, 440.00)
            SoundProfile.STORYBOOK ->
                // Bright cheerful marimba major arpeggio (C, E, G, C5, E5)
                if (isChampion) doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
                else doubleArrayOf(523.25, 659.25, 783.99)
            else ->
                // Noble major triad + octave (A, C#, E, A4 / G, B, D, G4)
                if (isChampion) doubleArrayOf(440.0, 554.37, 659.25, 880.0)
                else doubleArrayOf(392.0, 493.88, 587.33)
        }
        val harmonic2 = when (profile) {
            SoundProfile.RONIN -> 0.42
            SoundProfile.SLATE -> 0.22
            else -> 0.30
        }
        val stepSec = if (isChampion) 0.16 else 0.18
        for ((idx, freq) in notes.withIndex()) {
            val s0 = (idx * stepSec * sampleRate).toInt()
            val decay = if (idx == notes.lastIndex) 2.8 else 6.0
            val len = ((if (idx == notes.lastIndex) 0.72 else 0.36) * sampleRate).toInt()
            for (k in 0 until len) {
                val pos = s0 + k
                if (pos >= n) break
                val t = k.toDouble() / sampleRate
                val env = (t / 0.012).coerceAtMost(1.0) * exp(-t * decay)
                val v = (0.68 * sin(2.0 * PI * freq * t) +
                    harmonic2 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.0) +
                    0.12 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 9.0)) * env * 0.48
                val mixed = out[pos].toInt() + (v * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        // Subtle resonant taiko hit at the climax for Ronin champion!
        if (profile == SoundProfile.RONIN && isChampion) {
            val b0 = (0.64 * sampleRate).toInt()
            var ph = 0.0
            for (k in 0 until (0.45 * sampleRate).toInt()) {
                val pos = b0 + k
                if (pos >= n) break
                val t = k.toDouble() / sampleRate
                ph += 2.0 * PI * (118.0 * exp(-t * 4.5) + 46.0) / sampleRate
                val mixed = out[pos].toInt() + (sin(ph) * exp(-t * 6.5) * 0.55 * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    /** Playful retro-console comedic descending cadence for finishing in last place (~1.15 s). */
    private fun synthCeremonyLastPlace(profile: SoundProfile): ShortArray {
        val durSec = 1.18
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        // Classic playful descending chromatic step-down ending with a comedic pitch bend!
        val steps = doubleArrayOf(349.23, 329.63, 311.13, 293.66)
        val stepSec = 0.22
        for ((idx, freq) in steps.withIndex()) {
            val s0 = (idx * stepSec * sampleRate).toInt()
            val isLastNote = idx == steps.lastIndex
            val len = ((if (isLastNote) 0.50 else 0.21) * sampleRate).toInt()
            var ph = 0.0
            for (k in 0 until len) {
                val pos = s0 + k
                if (pos >= n) break
                val t = k.toDouble() / sampleRate
                val u = k.toDouble() / len
                val f = if (isLastNote) {
                    val wobble = if (profile == SoundProfile.STORYBOOK) sin(2.0 * PI * 7.5 * t) * 14.0 else 0.0
                    freq * (1.0 - 0.16 * u) + wobble
                } else {
                    freq
                }
                ph += 2.0 * PI * f / sampleRate
                val env = (t / 0.014).coerceAtMost(1.0) * exp(-t * (if (isLastNote) 3.4 else 7.5))
                val v = (0.72 * sin(ph) + 0.25 * sin(ph * 2.0)) * env * 0.50
                val mixed = out[pos].toInt() + (v * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    private fun synthChime(f1: Double, f2: Double, durSec: Double): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / sampleRate
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * 11.0)
            val v = (0.68 * sin(2.0 * PI * f1 * t) + 0.32 * sin(2.0 * PI * f2 * t)) * env * 0.62
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthInterval(f1: Double, f2: Double, durSec: Double): ShortArray {
        val n = (sampleRate * durSec).toInt()
        val secondStart = (sampleRate * 0.11).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t1 = i.toDouble() / sampleRate
            var v = sin(2.0 * PI * f1 * t1) * (t1 / 0.01).coerceAtMost(1.0) * exp(-t1 * 8.0) * 0.45
            if (i >= secondStart) {
                val t2 = (i - secondStart).toDouble() / sampleRate
                v += sin(2.0 * PI * f2 * t2) * (t2 / 0.01).coerceAtMost(1.0) * exp(-t2 * 7.0) * 0.52
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataBytes = pcm.size * 2
        val totalSize = 36 + dataBytes
        val header = ByteArray(44)
        fun putStr(off: Int, s: String) {
            for (i in s.indices) header[off + i] = s[i].code.toByte()
        }
        fun putIntLE(off: Int, v: Int) {
            header[off] = (v and 0xFF).toByte()
            header[off + 1] = ((v ushr 8) and 0xFF).toByte()
            header[off + 2] = ((v ushr 16) and 0xFF).toByte()
            header[off + 3] = ((v ushr 24) and 0xFF).toByte()
        }
        fun putShortLE(off: Int, v: Int) {
            header[off] = (v and 0xFF).toByte()
            header[off + 1] = ((v ushr 8) and 0xFF).toByte()
        }
        putStr(0, "RIFF")
        putIntLE(4, totalSize)
        putStr(8, "WAVE")
        putStr(12, "fmt ")
        putIntLE(16, 16)
        putShortLE(20, 1) // PCM
        putShortLE(22, 1) // Mono
        putIntLE(24, sampleRate)
        putIntLE(28, sampleRate * 2)
        putShortLE(32, 2)
        putShortLE(34, 16)
        putStr(36, "data")
        putIntLE(40, dataBytes)

        val body = ByteArray(dataBytes)
        for (i in pcm.indices) {
            val s = pcm[i].toInt()
            body[i * 2] = (s and 0xFF).toByte()
            body[i * 2 + 1] = ((s ushr 8) and 0xFF).toByte()
        }
        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(body)
        }
    }
}
