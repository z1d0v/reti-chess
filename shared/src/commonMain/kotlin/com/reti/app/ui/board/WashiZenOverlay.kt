package com.reti.app.ui.board

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Pure-Kotlin 60–120 FPS slow-motion Japanese Zen (*sumi-e* & *kare-sansui*) choreography for the **Washi** table:
 *
 * 1. [drawWashiSlowGlide] (~420 ms) — Every ordinary move glides with an unhurried quintic ease-out,
 *    subtle vertical breath & shadow, a dissolving dry-brush ink whisper trail, and concentric Kyoto
 *    rock-garden landing ripples.
 * 2. [drawWashiZenCapture] (~1,320 ms) — Slow-motion *sumi-e* capture poetry: a curved calligraphic
 *    brush glide, an organic *ensō* ink circle & vermilion *hanko* chop shimmer at the quiet moment of
 *    contact, graceful ink-into-paper dissolution of the captured piece, and feather-light drifting
 *    gold-leaf flecks & vermilion *momiji* petals.
 */
object WashiZenOverlay {

    private val SUMI_INK = Color(0xFF24211E)
    private val VERMILION = Color(0xFFB3302A)
    private val ANTIQUE_GOLD = Color(0xFF9C7638)
    private val GOLD_LEAF = Color(0xFFC8A05C)
    private val PAPER_LIGHT = Color(0xFFF9F6F0)

    /** Quintic ease-out for effortless, weightless Zen deceleration. */
    private fun easeOutQuint(t: Float): Float {
        val u = (1f - t.coerceIn(0f, 1f))
        return 1f - u * u * u * u * u
    }

    /** Smooth C2 quintic smootherstep for organic slow-motion fades. */
    private fun smootherStep(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * x * (x * (x * 6f - 15f) + 10f)
    }

    /**
     * Renders an unhurried 60–120 FPS slow-motion Zen glide for non-capture Washi moves.
     */
    fun DrawScope.drawWashiSlowGlide(
        progress: Float,
        fromTopLeft: Offset,
        toTopLeft: Offset,
        piece: Piece,
        set: ChessSetSpec,
        squareSize: Float,
        rotationDeg: Float,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val glide = easeOutQuint(p)
        val breath = sin(p * PI).toFloat().coerceIn(0f, 1f)

        val fromC = Offset(fromTopLeft.x + squareSize * 0.5f, fromTopLeft.y + squareSize * 0.5f)
        val toC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val dx = toC.x - fromC.x
        val dy = toC.y - fromC.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)

        // Subtle perpendicular zen arc (stronger for Knights leaping across the paper)
        val nx = -dy / dist
        val ny = dx / dist
        val arcSign = if (dx >= 0f) -1f else 1f
        val arcAmp = when (piece.type) {
            PieceType.KNIGHT -> squareSize * 0.24f
            else -> (dist * 0.045f).coerceAtMost(squareSize * 0.12f)
        }
        val liftY = -squareSize * 0.085f * breath

        fun posAt(u: Float): Offset {
            val arc = sin(u * PI).toFloat() * arcAmp * arcSign
            return Offset(
                fromC.x + dx * u + nx * arc,
                fromC.y + dy * u + ny * arc,
            )
        }

        // 1. Ephemeral dry-brush sumi ink whisper trail dissolving behind the piece
        val trailAlphaEnv = (1f - smootherStep((p - 0.55f) / 0.45f)) * 0.85f
        if (trailAlphaEnv > 0.01f && glide > 0.03f) {
            val steps = 8
            val tailStart = (glide - 0.52f).coerceAtLeast(0f)
            for (i in 0 until steps) {
                val t0 = tailStart + (glide - tailStart) * (i.toFloat() / steps)
                val t1 = tailStart + (glide - tailStart) * ((i + 1).toFloat() / steps)
                val segFrac = (i + 1).toFloat() / steps
                val p0 = posAt(t0)
                val p1 = posAt(t1)
                drawLine(
                    color = SUMI_INK.copy(alpha = 0.095f * segFrac * trailAlphaEnv),
                    start = p0,
                    end = p1,
                    strokeWidth = squareSize * (0.04f + 0.14f * segFrac),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ANTIQUE_GOLD.copy(alpha = 0.065f * segFrac * trailAlphaEnv),
                    start = p0,
                    end = p1,
                    strokeWidth = squareSize * (0.018f + 0.055f * segFrac),
                    cap = StrokeCap.Round,
                )
            }
        }

        // 2. Kare-sansui concentric landing ripples expanding softly as the piece settles
        if (p > 0.46f) {
            val rp = ((p - 0.46f) / 0.54f).coerceIn(0f, 1f)
            val rEase = 1f - (1f - rp).pow(3)
            val rAlpha = (1f - rp) * (1f - rp)
            drawCircle(
                color = ANTIQUE_GOLD.copy(alpha = 0.26f * rAlpha),
                radius = squareSize * (0.22f + 0.46f * rEase),
                center = toC,
                style = Stroke(width = (2.1f * (1f - rp * 0.45f)).coerceAtLeast(0.8f)),
            )
            if (rp > 0.16f) {
                val rp2 = ((rp - 0.16f) / 0.84f).coerceIn(0f, 1f)
                val rEase2 = 1f - (1f - rp2).pow(2)
                drawCircle(
                    color = SUMI_INK.copy(alpha = 0.14f * (1f - rp2) * (1f - rp2)),
                    radius = squareSize * (0.14f + 0.34f * rEase2),
                    center = toC,
                    style = Stroke(width = 1.3f),
                )
            }
        }

        // 3. Soft floating shadow & serene gliding piece
        val curC = posAt(glide)
        if (breath > 0.02f) {
            drawOval(
                color = SUMI_INK.copy(alpha = 0.13f * breath),
                topLeft = Offset(curC.x - squareSize * 0.28f, curC.y + squareSize * 0.24f),
                size = Size(squareSize * 0.56f, squareSize * 0.16f),
            )
        }
        val curTopLeft = Offset(curC.x - squareSize * 0.5f, curC.y - squareSize * 0.5f + liftY)
        drawPiece(
            piece = piece,
            set = set,
            topLeft = curTopLeft,
            squareSize = squareSize,
            rotationDeg = rotationDeg,
            scale = 1f + 0.055f * breath,
        )
    }

    /**
     * Renders a full ~1,320 ms slow-motion *sumi-e* Zen capture across the capture square
     * (and delicately into neighboring paper space) at native 60–120 FPS.
     */
    fun DrawScope.drawWashiZenCapture(
        progress: Float,
        fromTopLeft: Offset,
        toTopLeft: Offset,
        captureSquareTopLeft: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        squareSize: Float,
        attackerRotationBase: Float,
        defenderRotationBase: Float,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val fromC = Offset(fromTopLeft.x + squareSize * 0.5f, fromTopLeft.y + squareSize * 0.5f)
        val toC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val capC = Offset(captureSquareTopLeft.x + squareSize * 0.5f, captureSquareTopLeft.y + squareSize * 0.5f)

        val dx = toC.x - fromC.x
        val dy = toC.y - fromC.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
        val nx = -dy / dist
        val ny = dx / dist
        val arcSign = if (dx >= 0f) -1f else 1f
        val moveAngle = atan2(dy.toDouble(), dx.toDouble()).toFloat()

        // Piece-respectful Zen weight & brush geometry
        val ensoRadiusMul = when (attacker.type) {
            PieceType.PAWN -> 0.72f
            PieceType.KNIGHT -> 0.84f
            PieceType.BISHOP -> 0.86f
            PieceType.ROOK -> 0.92f
            PieceType.QUEEN -> 1.04f
            PieceType.KING -> 0.98f
        }
        val ensoStrokeMul = when (attacker.type) {
            PieceType.PAWN -> 0.075f
            PieceType.KNIGHT, PieceType.BISHOP -> 0.095f
            PieceType.ROOK -> 0.115f
            PieceType.QUEEN, PieceType.KING -> 0.125f
        }
        val arcAmp = when (attacker.type) {
            PieceType.KNIGHT -> squareSize * 0.34f
            PieceType.BISHOP, PieceType.QUEEN -> (dist * 0.08f).coerceAtMost(squareSize * 0.24f)
            else -> (dist * 0.055f).coerceAtMost(squareSize * 0.16f)
        }

        // Phase 1: Slow-motion approach (0.00 .. 0.44)
        val approachRaw = (p / 0.44f).coerceIn(0f, 1f)
        val approach = smootherStep(approachRaw)
        val approachBreath = sin(approachRaw * PI).toFloat().coerceIn(0f, 1f)

        fun approachPos(u: Float): Offset {
            val arc = sin(u * PI).toFloat() * arcAmp * arcSign
            return Offset(
                fromC.x + dx * u + nx * arc,
                fromC.y + dy * u + ny * arc,
            )
        }

        // 1. Watercolor ink wash blooming softly into the washi paper at moment of contact (0.36..1.00)
        if (p > 0.34f) {
            val washT = ((p - 0.34f) / 0.66f).coerceIn(0f, 1f)
            val washExpand = easeOutQuint(washT)
            val washFade = when {
                washT < 0.18f -> washT / 0.18f
                else -> 1f - smootherStep((washT - 0.18f) / 0.82f)
            }
            val washR = squareSize * (0.45f + ensoRadiusMul * 0.92f * washExpand)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SUMI_INK.copy(alpha = 0.14f * washFade),
                        ANTIQUE_GOLD.copy(alpha = 0.09f * washFade),
                        Color.Transparent,
                    ),
                    center = capC,
                    radius = washR,
                ),
                radius = washR,
                center = capC,
            )

            // Dual serene water-ring ripples radiating gently outward
            for (ringIdx in 0..1) {
                val delay = ringIdx * 0.14f
                if (washT > delay) {
                    val rt = ((washT - delay) / (1f - delay)).coerceIn(0f, 1f)
                    val re = 1f - (1f - rt).pow(3)
                    val ra = (1f - rt) * (1f - rt)
                    val ringR = squareSize * (0.28f + (ensoRadiusMul + 0.42f + ringIdx * 0.18f) * re)
                    drawCircle(
                        color = (if (ringIdx == 0) ANTIQUE_GOLD else SUMI_INK).copy(alpha = (if (ringIdx == 0) 0.28f else 0.16f) * ra),
                        radius = ringR,
                        center = capC,
                        style = Stroke(width = (2.2f - ringIdx * 0.7f) * (1f - rt * 0.4f)),
                    )
                }
            }
        }

        // 2. Continuous calligraphic sumi-e approach stroke fading into the paper
        val trailFade = 1f - smootherStep((p - 0.36f) / 0.42f)
        if (trailFade > 0.01f && approach > 0.02f) {
            val segments = 14
            for (i in 0 until segments) {
                val u0 = approach * (i.toFloat() / segments)
                val u1 = approach * ((i + 1).toFloat() / segments)
                val taper = sin(((i + 0.5f) / segments) * PI).toFloat().coerceIn(0.15f, 1f)
                val segAlpha = ((i + 1).toFloat() / segments) * trailFade
                val p0 = approachPos(u0)
                val p1 = approachPos(u1)
                drawLine(
                    color = SUMI_INK.copy(alpha = 0.22f * segAlpha),
                    start = p0,
                    end = p1,
                    strokeWidth = squareSize * (0.045f + 0.16f * taper),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = GOLD_LEAF.copy(alpha = 0.14f * segAlpha),
                    start = p0,
                    end = p1,
                    strokeWidth = squareSize * (0.016f + 0.045f * taper),
                    cap = StrokeCap.Round,
                )
            }
        }

        // 3. Slow-motion Sumi-e Ensō brush circle painting around the capture square (0.36..0.96)
        if (p > 0.36f) {
            val ensoDraw = easeOutQuint(((p - 0.36f) / 0.34f).coerceIn(0f, 1f))
            val ensoFade = 1f - smootherStep(((p - 0.64f) / 0.36f).coerceIn(0f, 1f))
            if (ensoFade > 0.01f && ensoDraw > 0.01f) {
                val r = squareSize * ensoRadiusMul * (0.86f + 0.14f * ensoDraw)
                val startDeg = (moveAngle * 180f / PI.toFloat()) - 145f
                val sweepDeg = 334f * ensoDraw
                val strokePx = squareSize * ensoStrokeMul

                // Primary wet sumi brush arc
                drawArc(
                    color = SUMI_INK.copy(alpha = 0.62f * ensoFade),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(capC.x - r, capC.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
                // Dry-brush feathery inner echo
                val innerR = r - strokePx * 0.55f
                drawArc(
                    color = SUMI_INK.copy(alpha = 0.20f * ensoFade),
                    startAngle = startDeg + 8f,
                    sweepAngle = sweepDeg * 0.90f,
                    useCenter = false,
                    topLeft = Offset(capC.x - innerR, capC.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = strokePx * 0.38f, cap = StrokeCap.Round),
                )
                // Queen & King honor with an ultra-delicate gold-leaf halo thread
                if (attacker.type == PieceType.QUEEN || attacker.type == PieceType.KING) {
                    val goldR = r + strokePx * 0.55f
                    drawArc(
                        color = GOLD_LEAF.copy(alpha = 0.42f * ensoFade),
                        startAngle = startDeg + 18f,
                        sweepAngle = sweepDeg * 0.78f,
                        useCenter = false,
                        topLeft = Offset(capC.x - goldR, capC.y - goldR),
                        size = Size(goldR * 2f, goldR * 2f),
                        style = Stroke(width = strokePx * 0.22f, cap = StrokeCap.Round),
                    )
                }
            }
        }

        // 4. Defender gracefully dissolving like ink diffusing into wet washi paper (0.38..0.86)
        val dissolveT = ((p - 0.38f) / 0.48f).coerceIn(0f, 1f)
        val defenderAlpha = 1f - smootherStep(dissolveT)
        if (defenderAlpha > 0.015f) {
            val driftUp = -squareSize * 0.16f * easeOutQuint(dissolveT)
            val driftSide = (if (dx >= 0f) 1f else -1f) * squareSize * 0.08f * easeOutQuint(dissolveT)
            val defScale = 1f + 0.08f * dissolveT
            val defTilt = (if (dx >= 0f) 1f else -1f) * 7f * dissolveT
            drawPiece(
                piece = defender,
                set = set,
                topLeft = Offset(captureSquareTopLeft.x + driftSide, captureSquareTopLeft.y + driftUp),
                squareSize = squareSize,
                alpha = defenderAlpha,
                rotationDeg = defenderRotationBase + defTilt,
                scale = defScale,
            )
        }

        // 5. Capturing piece: slow-motion glide -> calm settling breath on destination square
        val curC = if (p < 0.44f) approachPos(approach) else toC
        val settleT = ((p - 0.44f) / 0.34f).coerceIn(0f, 1f)
        val settleScale = if (p < 0.44f) {
            1f + 0.075f * approachBreath
        } else {
            1f + 0.032f * sin(settleT * PI).toFloat() * (1f - settleT * 0.5f)
        }
        val liftY = if (p < 0.44f) -squareSize * 0.11f * approachBreath else 0f

        if (approachBreath > 0.02f && p < 0.46f) {
            drawOval(
                color = SUMI_INK.copy(alpha = 0.14f * approachBreath),
                topLeft = Offset(curC.x - squareSize * 0.30f, curC.y + squareSize * 0.24f),
                size = Size(squareSize * 0.60f, squareSize * 0.17f),
            )
        }
        drawPiece(
            piece = attacker,
            set = set,
            topLeft = Offset(curC.x - squareSize * 0.5f, curC.y - squareSize * 0.5f + liftY),
            squareSize = squareSize,
            rotationDeg = attackerRotationBase,
            scale = settleScale,
        )

        // 6. Quiet Vermilion Hanko seal impression at upper-right of the ensō (0.43..0.84)
        if (p in 0.43f..0.86f) {
            val sealIn = easeOutQuint(((p - 0.43f) / 0.12f).coerceIn(0f, 1f))
            val sealOut = 1f - smootherStep(((p - 0.64f) / 0.22f).coerceIn(0f, 1f))
            val sealAlpha = (sealIn * sealOut).coerceIn(0f, 1f)
            if (sealAlpha > 0.02f) {
                val sealSz = squareSize * 0.24f * (1.22f - 0.22f * sealIn)
                val sealCenter = Offset(capC.x + squareSize * 0.46f, capC.y - squareSize * 0.44f)
                val sx = sealCenter.x - sealSz * 0.5f
                val sy = sealCenter.y - sealSz * 0.5f

                // Whisper vermilion halo on stamp press
                val haloT = ((p - 0.46f) / 0.24f).coerceIn(0f, 1f)
                if (haloT in 0.01f..0.99f) {
                    drawCircle(
                        color = VERMILION.copy(alpha = 0.32f * (1f - haloT) * sealOut),
                        radius = sealSz * (0.65f + 0.70f * haloT),
                        center = sealCenter,
                        style = Stroke(width = 1.6f),
                    )
                }

                drawRoundRect(
                    color = VERMILION.copy(alpha = 0.88f * sealAlpha),
                    topLeft = Offset(sx, sy),
                    size = Size(sealSz, sealSz),
                    cornerRadius = CornerRadius(sealSz * 0.18f, sealSz * 0.18f),
                )
                drawRoundRect(
                    color = PAPER_LIGHT.copy(alpha = 0.82f * sealAlpha),
                    topLeft = Offset(sx + sealSz * 0.14f, sy + sealSz * 0.14f),
                    size = Size(sealSz * 0.72f, sealSz * 0.72f),
                    cornerRadius = CornerRadius(sealSz * 0.10f, sealSz * 0.10f),
                    style = Stroke(width = 1.25f),
                )
                // Minimal Zen kanji-inspired inner stamp lines
                drawLine(
                    color = PAPER_LIGHT.copy(alpha = 0.84f * sealAlpha),
                    start = Offset(sx + sealSz * 0.32f, sy + sealSz * 0.38f),
                    end = Offset(sx + sealSz * 0.68f, sy + sealSz * 0.38f),
                    strokeWidth = 1.3f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = PAPER_LIGHT.copy(alpha = 0.84f * sealAlpha),
                    start = Offset(sx + sealSz * 0.50f, sy + sealSz * 0.28f),
                    end = Offset(sx + sealSz * 0.50f, sy + sealSz * 0.72f),
                    strokeWidth = 1.3f,
                    cap = StrokeCap.Round,
                )
            }
        }

        // 7. Slow-motion drifting sumi droplets, antique gold leaf flecks & vermilion momiji petals (0.40..1.00)
        if (p > 0.39f) {
            val mt = ((p - 0.39f) / 0.61f).coerceIn(0f, 1f)
            val moteEase = easeOutQuint(mt)
            val moteFade = sin(mt.coerceAtMost(0.99f) * PI).toFloat().coerceIn(0f, 1f) * (1f - mt * 0.35f)
            if (moteFade > 0.01f) {
                val count = 14
                for (i in 0 until count) {
                    val baseAngle = moveAngle + (i / count.toFloat()) * (2f * PI.toFloat()) + sin(i * 1.7f) * 0.18f
                    val spread = squareSize * (0.28f + (0.68f + (i % 4) * 0.22f) * moteEase)
                    // Gentle laminar breeze curving smoothly in slow motion
                    val breezeX = cos(baseAngle) * spread + sin(mt * 3.1f + i * 0.9f) * squareSize * 0.12f
                    val breezeY = sin(baseAngle) * spread - mt * squareSize * 0.14f + cos(mt * 2.5f + i) * squareSize * 0.07f
                    val mx = capC.x + breezeX
                    val my = capC.y + breezeY

                    when (i % 3) {
                        0 -> {
                            // Vermilion momiji petal gently tumbling in slow motion
                            val pw = squareSize * (0.095f + (i % 2) * 0.025f)
                            val ph = pw * 0.52f
                            rotate(degrees = i * 37f + mt * 95f, pivot = Offset(mx, my)) {
                                drawOval(
                                    color = VERMILION.copy(alpha = 0.72f * moteFade),
                                    topLeft = Offset(mx - pw * 0.5f, my - ph * 0.5f),
                                    size = Size(pw, ph),
                                )
                            }
                        }
                        1 -> {
                            // Antique gold-leaf fleck catching soft light
                            val gs = squareSize * (0.055f + (i % 2) * 0.02f)
                            rotate(degrees = i * 52f - mt * 78f, pivot = Offset(mx, my)) {
                                drawRect(
                                    color = GOLD_LEAF.copy(alpha = 0.76f * moteFade),
                                    topLeft = Offset(mx - gs * 0.5f, my - gs * 0.5f),
                                    size = Size(gs, gs),
                                )
                            }
                        }
                        else -> {
                            // Translucent sumi ink droplet diffusing on warm paper
                            val r = squareSize * (0.032f + (i % 3) * 0.012f)
                            drawCircle(
                                color = SUMI_INK.copy(alpha = 0.42f * moteFade),
                                radius = r,
                                center = Offset(mx, my),
                            )
                        }
                    }
                }
            }
        }
    }
}
