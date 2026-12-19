package com.reti.app.audio

import com.reti.app.chess.PieceType
import com.reti.app.theme.SoundProfile
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure-Kotlin procedural 16-bit mono PCM & RIFF WAV synthesizer.
 *
 * Shared identically between Android (`SoundPool` via cached WAVs) and future iOS (`AVAudioEngine` /
 * `AVAudioPlayer` from in-memory PCM/WAV bytes). Every table gets its own tactile material timbre,
 * piece-specific combat soundscapes, game-end chords, and Ascent finale fanfares.
 */
object RetiSoundSynth {

    const val SAMPLE_RATE = 22_050
    const val CACHE_VERSION = "reti_sfx_v12"

    fun synthMove(profile: SoundProfile): ShortArray = when (profile) {
        SoundProfile.SLATE -> synthTap(640.0, 1450.0, 0.048, noise = 0.25)
        SoundProfile.WOODBLOCK -> synthTap(540.0, 1180.0, 0.075, noise = 0.12)
        SoundProfile.HARDWOOD -> synthTap(215.0, 620.0, 0.082, noise = 0.18)
        SoundProfile.RONIN -> synthTap(310.0, 1280.0, 0.070, noise = 0.20)
        SoundProfile.STORYBOOK -> synthToyPop(340.0, 560.0, 0.065)
    }

    fun synthCapture(profile: SoundProfile): ShortArray = when (profile) {
        SoundProfile.SLATE -> synthModernCapture()
        SoundProfile.WOODBLOCK -> synthWashiZenCapture()
        SoundProfile.HARDWOOD -> synthWalnutCapture()
        SoundProfile.RONIN -> synthRoninDuel(PieceType.PAWN)
        SoundProfile.STORYBOOK -> synthFableFight(PieceType.PAWN)
    }

    /**
     * ~0.48 s Swiss-horological slate capture for **Modern**:
     * precision contact click at 0.22 s followed by a refined damped titanium harmonic glint.
     */
    fun synthModernCapture(): ShortArray {
        val durSec = 0.48
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(1929)
        val hitSec = 0.22
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var v = 0.0
            if (t < hitSec) {
                val u = t / hitSec
                v += (rng.nextDouble() * 2.0 - 1.0) * 0.028 * sin(PI * u)
            } else {
                val th = t - hitSec
                val click = (0.58 * sin(2.0 * PI * 760.0 * th) + 0.34 * sin(2.0 * PI * 1840.0 * th)) * exp(-th * 78.0)
                val noise = (rng.nextDouble() * 2.0 - 1.0) * 0.22 * exp(-th * 190.0)
                val glint = (0.20 * sin(2.0 * PI * 1174.66 * th) * exp(-th * 11.5) +
                    0.09 * sin(2.0 * PI * 2349.32 * th) * exp(-th * 16.0)) * (1.0 - exp(-th * 90.0))
                v += click + noise + glint
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.84).toInt().toShort()
        }
        return out
    }

    /**
     * ~0.64 s heirloom weighted-Staunton capture for **Walnut**:
     * subtle green-baize sweep -> resonant weighted hardwood knock at 0.31 s -> warm mahogany body resonance.
     */
    fun synthWalnutCapture(): ShortArray {
        val durSec = 0.64
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(1849)
        val hitSec = 0.31
        val tipSec = 0.39
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var v = 0.0
            if (t < hitSec) {
                val u = t / hitSec
                v += (rng.nextDouble() * 2.0 - 1.0) * 0.036 * sin(PI * u)
            }
            if (t >= hitSec) {
                val th = t - hitSec
                val body = (0.64 * sin(2.0 * PI * 196.0 * th) * exp(-th * 26.0) +
                    0.34 * sin(2.0 * PI * 515.0 * th) * exp(-th * 54.0))
                val knock = (rng.nextDouble() * 2.0 - 1.0) * 0.24 * exp(-th * 125.0)
                v += body + knock
            }
            if (t >= tipSec) {
                val tt = t - tipSec
                v += (0.28 * sin(2.0 * PI * 245.0 * tt) + 0.16 * sin(2.0 * PI * 610.0 * tt) * exp(-tt * 65.0)) * exp(-tt * 34.0)
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.86).toInt().toShort()
        }
        return out
    }

    /**
     * ~1.18 s meditative Kyoto capture soundscape for **Washi**:
     * a hushed dry *hinoki* woodblock brush-click followed at the exact slow-motion *ensō* touch
     * by a warm, slow-decay temple *rin* singing-bowl harmonic shimmer.
     */
    fun synthWashiZenCapture(): ShortArray {
        val durSec = 1.18
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(1921)
        val bowlStartSec = 0.36

        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            var v = 0.0

            // 1. Soft dry-brush paper whisper during approach (0.00..0.38 s)
            if (t < 0.38) {
                val u = t / 0.38
                val brushEnv = sin(PI * u) * 0.055
                v += (rng.nextDouble() * 2.0 - 1.0) * brushEnv
            }

            // 2. Poised dry hinoki woodblock touch right as the piece arrives (0.34 s)
            if (t >= 0.34) {
                val tw = t - 0.34
                val woodEnv = exp(-tw * 42.0)
                v += (0.48 * sin(2.0 * PI * 495.0 * tw) + 0.22 * sin(2.0 * PI * 1040.0 * tw) * exp(-tw * 75.0)) * woodEnv
            }

            // 3. Long-decay Zen rin temple singing-bowl harmonic blooming slowly across the dissolution
            if (t >= bowlStartSec) {
                val tb = t - bowlStartSec
                val attack = (1.0 - exp(-tb * 48.0))
                val decay1 = exp(-tb * 3.1)
                val decay2 = exp(-tb * 4.4)
                val decay3 = exp(-tb * 6.8)
                // Gentle 1.8 Hz shimmer beating characteristic of bronze temple bowls
                val shimmer = 0.88 + 0.12 * sin(2.0 * PI * 1.8 * tb)
                val bowl = (
                    0.34 * sin(2.0 * PI * 528.0 * tb) * decay1 * shimmer +
                        0.15 * sin(2.0 * PI * 1058.5 * tb) * decay2 +
                        0.06 * sin(2.0 * PI * 1589.0 * tb) * decay3
                    ) * attack
                v += bowl
            }

            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.84).toInt().toShort()
        }
        return out
    }

    fun synthTap(f1: Double, f2: Double, durSec: Double, noise: Double): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(f1.toInt() * 31 + f2.toInt())
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * (6.2 / durSec))
            val clickEnv = exp(-t * 140.0)
            val body = 0.65 * sin(2.0 * PI * f1 * t) + 0.35 * sin(2.0 * PI * f2 * t) * exp(-t * 45.0)
            val nVal = (rng.nextDouble() * 2.0 - 1.0) * noise * clickEnv
            val sample = ((body * env + nVal) * 0.78).coerceIn(-1.0, 1.0)
            out[i] = (sample * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun synthDoubleStrike(f1: Double, f2: Double, durSec: Double, gapSec: Double): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val gap = (SAMPLE_RATE * gapSec).toInt()
        val out = ShortArray(n)
        val rng = Random(f1.toInt() * 17)
        for (i in 0 until n) {
            val t1 = i.toDouble() / SAMPLE_RATE
            val e1 = exp(-t1 * 85.0)
            var v = (0.55 * sin(2.0 * PI * f2 * t1) + (rng.nextDouble() * 2.0 - 1.0) * 0.25 * exp(-t1 * 160.0)) * e1
            if (i >= gap) {
                val t2 = (i - gap).toDouble() / SAMPLE_RATE
                val e2 = exp(-t2 * 52.0)
                v += (0.72 * sin(2.0 * PI * f1 * t2) + 0.30 * sin(2.0 * PI * f2 * 0.85 * t2) * exp(-t2 * 90.0)) * e2
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.82).toInt().toShort()
        }
        return out
    }

    fun synthCastleTap(): ShortArray {
        val tap1 = synthTap(300.0, 820.0, 0.065, 0.22)
        val tap2 = synthTap(360.0, 940.0, 0.065, 0.20)
        val gap = (SAMPLE_RATE * 0.095).toInt()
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

    fun synthToyPop(fStart: Double, fEnd: Double, durSec: Double): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val u = i.toDouble() / n
            val freq = fStart + (fEnd - fStart) * (1.0 - (1.0 - u) * (1.0 - u))
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val env = sin(PI * u) * exp(-u * 2.6)
            val s = (sin(phase) * 0.8 + sin(phase * 2.0) * 0.2) * env
            out[i] = (s.coerceIn(-1.0, 1.0) * Short.MAX_VALUE * 0.82).toInt().toShort()
        }
        return out
    }

    /** Piece-specific ~640 ms storybook capture acoustics for Fable. */
    fun synthFableFight(type: PieceType): ShortArray {
        val durSec = 0.64
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(2026 + type.ordinal * 37)

        fun addPulse(startSec: Double, lenSec: Double, fStart: Double, fEnd: Double, amp: Double, noiseAmp: Double) {
            val s0 = (startSec * SAMPLE_RATE).toInt()
            val len = (lenSec * SAMPLE_RATE).toInt()
            var ph = 0.0
            for (k in 0 until len) {
                val idx = s0 + k
                if (idx !in 0 until n) break
                val u = k.toDouble() / len
                val freq = fStart + (fEnd - fStart) * u
                ph += 2.0 * PI * freq / SAMPLE_RATE
                val env = exp(-u * 4.2) * sin(PI * u.coerceAtMost(0.99))
                val v = (sin(ph) * amp + (rng.nextDouble() * 2.0 - 1.0) * noiseAmp) * env
                val mixed = out[idx].toInt() + (v * Short.MAX_VALUE).toInt()
                out[idx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }

        when (type) {
            PieceType.PAWN -> {
                addPulse(0.02, 0.08, 300.0, 480.0, 0.36, 0.10)
                addPulse(0.11, 0.08, 340.0, 520.0, 0.38, 0.10)
                addPulse(0.24, 0.14, 480.0, 210.0, 0.68, 0.28)
                addPulse(0.42, 0.18, 380.0, 740.0, 0.56, 0.05)
            }
            PieceType.ROOK -> {
                addPulse(0.02, 0.14, 280.0, 620.0, 0.34, 0.05)
                addPulse(0.18, 0.12, 560.0, 140.0, 0.42, 0.12)
                addPulse(0.29, 0.28, 128.0, 46.0, 0.88, 0.32)
                addPulse(0.36, 0.16, 220.0, 95.0, 0.45, 0.18)
            }
            PieceType.KNIGHT -> {
                addPulse(0.03, 0.16, 260.0, 680.0, 0.46, 0.06)
                addPulse(0.24, 0.11, 520.0, 260.0, 0.62, 0.24)
                addPulse(0.34, 0.11, 580.0, 310.0, 0.64, 0.22)
                addPulse(0.46, 0.16, 420.0, 880.0, 0.52, 0.05)
            }
            PieceType.BISHOP -> {
                addPulse(0.04, 0.12, 660.0, 988.0, 0.44, 0.03)
                addPulse(0.14, 0.12, 880.0, 1318.0, 0.48, 0.04)
                addPulse(0.24, 0.16, 1175.0, 1760.0, 0.52, 0.06)
                addPulse(0.38, 0.22, 520.0, 1046.0, 0.42, 0.14)
            }
            PieceType.QUEEN -> {
                addPulse(0.03, 0.15, 523.0, 784.0, 0.42, 0.05)
                addPulse(0.18, 0.16, 784.0, 1175.0, 0.50, 0.06)
                addPulse(0.32, 0.18, 1046.0, 1568.0, 0.55, 0.05)
                addPulse(0.46, 0.16, 1318.0, 1760.0, 0.42, 0.03)
            }
            PieceType.KING -> {
                addPulse(0.03, 0.10, 220.0, 260.0, 0.44, 0.12)
                addPulse(0.15, 0.10, 240.0, 280.0, 0.46, 0.12)
                addPulse(0.27, 0.24, 185.0, 72.0, 0.80, 0.26)
                addPulse(0.34, 0.28, 523.0, 784.0, 0.52, 0.04)
            }
        }
        return out
    }

    /** Piece-specific ~1,800 ms cinematic manga duel acoustics for Ronin (synced to 1,850 ms cut-in). */
    fun synthRoninDuel(type: PieceType): ShortArray {
        val durSec = 1.80
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(1921 + type.ordinal * 53)

        fun mix(idx: Int, v: Double) {
            if (idx !in 0 until n) return
            val m = out[idx].toInt() + (v * Short.MAX_VALUE).toInt()
            out[idx] = m.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        fun addUnsheathe(startSec: Double, lenSec: Double, fStart: Double = 1400.0) {
            val d0 = (startSec * SAMPLE_RATE).toInt()
            val dLen = (lenSec * SAMPLE_RATE).toInt()
            for (k in 0 until dLen) {
                val u = k.toDouble() / dLen
                val env = sin(PI * u) * exp(-u * 1.4) * 0.40
                val f = fStart + 1850.0 * u
                val s = sin(2.0 * PI * f * k / SAMPLE_RATE) * 0.55 +
                    sin(2.0 * PI * (f * 1.53) * k / SAMPLE_RATE) * 0.25 +
                    (rng.nextDouble() * 2.0 - 1.0) * 0.30
                mix(d0 + k, s * env)
            }
        }

        fun addSteelParry(startSec: Double, baseFreq: Double, amp: Double, lenSec: Double) {
            val s0 = (startSec * SAMPLE_RATE).toInt()
            val len = (lenSec * SAMPLE_RATE).toInt()
            for (k in 0 until len) {
                val t = k.toDouble() / SAMPLE_RATE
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
            val s0 = (startSec * SAMPLE_RATE).toInt()
            val len = (lenSec * SAMPLE_RATE).toInt()
            for (k in 0 until len) {
                val u = k.toDouble() / len
                val env = sin(PI * u) * amp
                val f = (240.0 + 540.0 * sin(PI * u)) * pitchMul
                val v = sin(2.0 * PI * f * k / SAMPLE_RATE) * 0.35 + (rng.nextDouble() * 2.0 - 1.0) * 0.65
                mix(s0 + k, v * env)
            }
        }

        fun addTaikoOrGong(startSec: Double, lenSec: Double, fTop: Double, fFloor: Double, amp: Double) {
            val b0 = (startSec * SAMPLE_RATE).toInt()
            val bLen = (lenSec * SAMPLE_RATE).toInt()
            var ph = 0.0
            for (k in 0 until bLen) {
                val t = k.toDouble() / SAMPLE_RATE
                val freq = fTop * exp(-t * 4.5) + fFloor
                ph += 2.0 * PI * freq / SAMPLE_RATE
                val env = exp(-t * (5.8 / lenSec.coerceAtLeast(0.2)))
                mix(b0 + k, (sin(ph) * 0.8 + sin(ph * 1.62) * 0.2) * env * amp)
            }
        }

        when (type) {
            PieceType.PAWN -> {
                addAirSlash(0.32, 0.22, 0.34, 1.25)
                addAirSlash(0.58, 0.44, 0.48, 0.92)
                addTaikoOrGong(1.14, 0.24, 240.0, 96.0, 0.66)
                addSteelParry(1.18, 660.0, 0.24, 0.42)
            }
            PieceType.KNIGHT -> {
                for (hStep in 0 until 5) {
                    addTaikoOrGong(0.14 + hStep * 0.16, 0.10, 195.0, 72.0, 0.52 + hStep * 0.05)
                }
                addAirSlash(0.76, 0.26, 0.60, 1.40)
                addSteelParry(1.00, 1560.0, 0.86, 0.48)
                addTaikoOrGong(1.00, 0.52, 138.0, 46.0, 0.84)
            }
            PieceType.BISHOP -> {
                for (tStep in 0 until 5) {
                    addSteelParry(0.38 + tStep * 0.10, 1320.0 + tStep * 140.0, 0.34, 0.16)
                }
                addAirSlash(0.92, 0.46, 0.62, 1.65)
                addTaikoOrGong(0.94, 0.72, 340.0, 148.0, 0.88)
                addSteelParry(0.94, 988.0, 0.55, 0.62)
            }
            PieceType.ROOK -> {
                addTaikoOrGong(0.20, 0.22, 108.0, 36.0, 0.74)
                addTaikoOrGong(0.52, 0.22, 104.0, 34.0, 0.78)
                addSteelParry(0.64, 720.0, 0.54, 0.18)
                addAirSlash(0.84, 0.20, 0.58, 0.52)
                addSteelParry(1.04, 580.0, 0.84, 0.44)
                addTaikoOrGong(1.03, 0.68, 114.0, 30.0, 0.96)
            }
            PieceType.QUEEN -> {
                addSteelParry(0.14, 1568.0, 0.34, 0.24)
                addAirSlash(0.46, 0.28, 0.48, 1.38)
                addAirSlash(0.74, 0.26, 0.52, 1.52)
                addSteelParry(1.04, 1860.0, 0.72, 0.20)
                addSteelParry(1.18, 2120.0, 0.54, 0.16)
                addTaikoOrGong(1.26, 0.54, 293.66, 98.0, 0.80)
                addSteelParry(1.28, 1318.5, 0.50, 0.48)
            }
            PieceType.KING -> {
                addTaikoOrGong(0.14, 0.56, 86.0, 34.0, 0.52)
                addUnsheathe(0.42, 0.34, 980.0)
                addAirSlash(0.92, 0.22, 0.62, 0.74)
                addSteelParry(1.02, 1280.0, 0.88, 0.64)
                addTaikoOrGong(1.00, 0.74, 152.0, 38.0, 0.96)
            }
        }
        return out
    }

    /** Dramatic ~1.85 s cinematic Checkmate fanfare (synced to 4.2 s Checkmate climax). */
    fun synthCheckmateCue(profile: SoundProfile): ShortArray {
        val durSec = 1.85
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val rng = Random(4219 + profile.ordinal * 41)

        fun mix(idx: Int, v: Double) {
            if (idx !in 0 until n) return
            val m = out[idx].toInt() + (v * Short.MAX_VALUE).toInt()
            out[idx] = m.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val strikeAt = if (profile == SoundProfile.RONIN) 0.58 else 0.14
        val b0 = (strikeAt * SAMPLE_RATE).toInt()
        var ph = 0.0
        for (k in 0 until (0.85 * SAMPLE_RATE).toInt()) {
            val t = k.toDouble() / SAMPLE_RATE
            val f = 148.0 * exp(-t * 3.6) + 42.0
            ph += 2.0 * PI * f / SAMPLE_RATE
            val env = (t / 0.008).coerceAtMost(1.0) * exp(-t * 3.8)
            mix(b0 + k, (sin(ph) * 0.75 + sin(ph * 1.5) * 0.25) * env * 0.65)
        }
        if (profile == SoundProfile.RONIN) {
            for (k in 0 until (0.34 * SAMPLE_RATE).toInt()) {
                val t = k.toDouble() / SAMPLE_RATE
                val env = exp(-t * 8.5)
                val v = (0.45 * sin(2.0 * PI * 1480.0 * t) + 0.35 * sin(2.0 * PI * 2220.0 * t) + (rng.nextDouble() * 2.0 - 1.0) * 0.35 * exp(-t * 60.0)) * env * 0.58
                mix((0.55 * SAMPLE_RATE).toInt() + k, v)
            }
        }

        val notes = when (profile) {
            SoundProfile.WOODBLOCK, SoundProfile.RONIN -> doubleArrayOf(293.66, 392.00, 440.00, 587.33)
            SoundProfile.STORYBOOK -> doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            else -> doubleArrayOf(392.00, 493.88, 587.33, 783.99)
        }
        val baseStart = if (profile == SoundProfile.RONIN) 0.62 else 0.18
        for ((idx, freq) in notes.withIndex()) {
            val s0 = ((baseStart + idx * 0.16) * SAMPLE_RATE).toInt()
            val len = ((if (idx == notes.lastIndex) 0.95 else 0.45) * SAMPLE_RATE).toInt()
            val decay = if (idx == notes.lastIndex) 2.2 else 4.8
            for (k in 0 until len) {
                val t = k.toDouble() / SAMPLE_RATE
                val env = (t / 0.015).coerceAtMost(1.0) * exp(-t * decay)
                val v = (0.68 * sin(2.0 * PI * freq * t) + 0.32 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 3.8)) * env * 0.44
                mix(s0 + k, v)
            }
        }
        return out
    }

    /** Theme-voiced end-of-game chord (~0.92 s): kind 0 = Victory, 1 = Defeat, 2 = Draw. */
    fun synthGameEndCue(profile: SoundProfile, kind: Int): ShortArray {
        val durSec = 0.94
        val n = (SAMPLE_RATE * durSec).toInt()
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
            val s0 = (idx * 0.14 * SAMPLE_RATE).toInt()
            val len = ((if (idx == notes.lastIndex) 0.56 else 0.32) * SAMPLE_RATE).toInt()
            val decay = if (idx == notes.lastIndex) 3.4 else 6.5
            for (k in 0 until len) {
                val pos = s0 + k
                if (pos >= n) break
                val t = k.toDouble() / SAMPLE_RATE
                val env = (t / 0.012).coerceAtMost(1.0) * exp(-t * decay)
                val v = (0.70 * sin(2.0 * PI * freq * t) + harmonic * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.5)) * env * 0.48
                val mixed = out[pos].toInt() + (v * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        if (profile == SoundProfile.RONIN && kind == 0) {
            val b0 = (0.28 * SAMPLE_RATE).toInt()
            var ph = 0.0
            for (k in 0 until (0.36 * SAMPLE_RATE).toInt()) {
                val pos = b0 + k
                if (pos >= n) break
                val t = k.toDouble() / SAMPLE_RATE
                ph += 2.0 * PI * (124.0 * exp(-t * 4.6) + 46.0) / SAMPLE_RATE
                val mixed = out[pos].toInt() + (sin(ph) * exp(-t * 7.2) * 0.48 * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    /** Theme-voiced ascending triumph or podium fanfare (~1.45 s for 1st, ~1.10 s for 2nd/3rd). */
    fun synthCeremonyFanfare(profile: SoundProfile, isChampion: Boolean): ShortArray {
        val durSec = if (isChampion) 1.45 else 1.10
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val notes = when (profile) {
            SoundProfile.WOODBLOCK, SoundProfile.RONIN ->
                if (isChampion) doubleArrayOf(293.66, 329.63, 392.00, 440.00, 587.33)
                else doubleArrayOf(293.66, 392.00, 440.00)
            SoundProfile.STORYBOOK ->
                if (isChampion) doubleArrayOf(523.25, 659.25, 783.99, 1046.50, 1318.51)
                else doubleArrayOf(523.25, 659.25, 783.99)
            else ->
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
            val s0 = (idx * stepSec * SAMPLE_RATE).toInt()
            val decay = if (idx == notes.lastIndex) 2.8 else 6.0
            val len = ((if (idx == notes.lastIndex) 0.72 else 0.36) * SAMPLE_RATE).toInt()
            for (k in 0 until len) {
                val pos = s0 + k
                if (pos >= n) break
                val t = k.toDouble() / SAMPLE_RATE
                val env = (t / 0.012).coerceAtMost(1.0) * exp(-t * decay)
                val v = (0.68 * sin(2.0 * PI * freq * t) +
                    harmonic2 * sin(2.0 * PI * freq * 2.0 * t) * exp(-t * 4.0) +
                    0.12 * sin(2.0 * PI * freq * 3.0 * t) * exp(-t * 9.0)) * env * 0.48
                val mixed = out[pos].toInt() + (v * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        if (profile == SoundProfile.RONIN && isChampion) {
            val b0 = (0.64 * SAMPLE_RATE).toInt()
            var ph = 0.0
            for (k in 0 until (0.45 * SAMPLE_RATE).toInt()) {
                val pos = b0 + k
                if (pos >= n) break
                val t = k.toDouble() / SAMPLE_RATE
                ph += 2.0 * PI * (118.0 * exp(-t * 4.5) + 46.0) / SAMPLE_RATE
                val mixed = out[pos].toInt() + (sin(ph) * exp(-t * 6.5) * 0.55 * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    /** Playful retro-console comedic descending cadence for finishing in last place (~1.18 s). */
    fun synthCeremonyLastPlace(profile: SoundProfile): ShortArray {
        val durSec = 1.18
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        val steps = doubleArrayOf(349.23, 329.63, 311.13, 293.66)
        val stepSec = 0.22
        for ((idx, freq) in steps.withIndex()) {
            val s0 = (idx * stepSec * SAMPLE_RATE).toInt()
            val isLastNote = idx == steps.lastIndex
            val len = ((if (isLastNote) 0.50 else 0.21) * SAMPLE_RATE).toInt()
            var ph = 0.0
            for (k in 0 until len) {
                val pos = s0 + k
                if (pos >= n) break
                val t = k.toDouble() / SAMPLE_RATE
                val u = k.toDouble() / len
                val f = if (isLastNote) {
                    val wobble = if (profile == SoundProfile.STORYBOOK) sin(2.0 * PI * 7.5 * t) * 14.0 else 0.0
                    freq * (1.0 - 0.16 * u) + wobble
                } else {
                    freq
                }
                ph += 2.0 * PI * f / SAMPLE_RATE
                val env = (t / 0.014).coerceAtMost(1.0) * exp(-t * (if (isLastNote) 3.4 else 7.5))
                val v = (0.72 * sin(ph) + 0.25 * sin(ph * 2.0)) * env * 0.50
                val mixed = out[pos].toInt() + (v * Short.MAX_VALUE).toInt()
                out[pos] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return out
    }

    fun synthChime(f1: Double, f2: Double, durSec: Double): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.008).coerceAtMost(1.0)
            val env = attack * exp(-t * 11.0)
            val v = (0.68 * sin(2.0 * PI * f1 * t) + 0.32 * sin(2.0 * PI * f2 * t)) * env * 0.62
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun synthInterval(f1: Double, f2: Double, durSec: Double): ShortArray {
        val n = (SAMPLE_RATE * durSec).toInt()
        val secondStart = (SAMPLE_RATE * 0.11).toInt()
        val out = ShortArray(n)
        for (i in 0 until n) {
            val t1 = i.toDouble() / SAMPLE_RATE
            var v = sin(2.0 * PI * f1 * t1) * (t1 / 0.01).coerceAtMost(1.0) * exp(-t1 * 8.0) * 0.45
            if (i >= secondStart) {
                val t2 = (i - secondStart).toDouble() / SAMPLE_RATE
                v += sin(2.0 * PI * f2 * t2) * (t2 / 0.01).coerceAtMost(1.0) * exp(-t2 * 7.0) * 0.52
            }
            out[i] = (v.coerceIn(-1.0, 1.0) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    /** Encodes 16-bit mono PCM samples into a standard RIFF WAV byte buffer (pure Kotlin). */
    fun encodeWavBytes(pcm: ShortArray, sampleRate: Int = SAMPLE_RATE): ByteArray {
        val dataBytes = pcm.size * 2
        val totalSize = 36 + dataBytes
        val wav = ByteArray(44 + dataBytes)
        fun putStr(off: Int, s: String) {
            for (i in s.indices) wav[off + i] = s[i].code.toByte()
        }
        fun putIntLE(off: Int, v: Int) {
            wav[off] = (v and 0xFF).toByte()
            wav[off + 1] = ((v ushr 8) and 0xFF).toByte()
            wav[off + 2] = ((v ushr 16) and 0xFF).toByte()
            wav[off + 3] = ((v ushr 24) and 0xFF).toByte()
        }
        fun putShortLE(off: Int, v: Int) {
            wav[off] = (v and 0xFF).toByte()
            wav[off + 1] = ((v ushr 8) and 0xFF).toByte()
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

        var outIdx = 44
        for (i in pcm.indices) {
            val s = pcm[i].toInt()
            wav[outIdx++] = (s and 0xFF).toByte()
            wav[outIdx++] = ((s ushr 8) and 0xFF).toByte()
        }
        return wav
    }
}
