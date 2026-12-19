package com.reti.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Pure-Kotlin 60–120 FPS heirloom parlor choreography for **Walnut** (1849 Collector Staunton):
 *
 * 1. [drawWalnutSignatureGlide] (~280 ms) — Weighted triple-loaded Staunton physical lift with a
 *    separated dark-umber drop shadow gliding across the satin wood below, subtle forward lean, and
 *    a warm amber candlelight sheen when the green-baize base settles home.
 * 2. [drawWalnutCapture] (~860 ms) — Classic over-the-board parlor sweep: the weighted attacking
 *    piece glides in and physically tips & sweeps the captured Staunton piece gracefully off the
 *    square along the line of momentum, while warm hearth-brass glints and candlelight dust motes rise.
 */
object WalnutSignatureOverlay {

    private val WARM_SHADOW = Color(0xFF140B06)
    private val BRASS_AMBER = Color(0xFFD6A467)
    private val CANDLE_GLOW = Color(0xFFF3C677)
    private val CREAM_SHEEN = Color(0xFFFFF4DC)

    private fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
    }

    private fun easeOutCubic(t: Float): Float {
        val u = 1f - t.coerceIn(0f, 1f)
        return 1f - u * u * u
    }

    /**
     * Renders Walnut's weighted 60–120 FPS Staunton lift-and-place glide (~280 ms).
     */
    fun DrawScope.drawWalnutSignatureGlide(
        progress: Float,
        fromTopLeft: Offset,
        toTopLeft: Offset,
        piece: Piece,
        set: ChessSetSpec,
        squareSize: Float,
        rotationDeg: Float,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val travel = easeInOutCubic((p / 0.88f).coerceIn(0f, 1f))
        val liftPhase = sin(((p / 0.88f).coerceIn(0f, 1f)) * PI).toFloat().coerceIn(0f, 1f)

        val fromC = Offset(fromTopLeft.x + squareSize * 0.5f, fromTopLeft.y + squareSize * 0.5f)
        val toC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val dx = toC.x - fromC.x
        val dy = toC.y - fromC.y

        val baseC = Offset(fromC.x + dx * travel, fromC.y + dy * travel)
        val maxLift = when (piece.type) {
            PieceType.KNIGHT -> squareSize * 0.28f
            PieceType.QUEEN, PieceType.KING -> squareSize * 0.14f
            else -> squareSize * 0.115f
        }
        val liftPx = maxLift * liftPhase

        // 1. Subtle warm candlelight sheen on wood touchdown (0.64..1.00)
        if (p > 0.64f) {
            val st = ((p - 0.64f) / 0.36f).coerceIn(0f, 1f)
            val sEase = easeOutCubic(st)
            val sFade = (1f - st) * (1f - st)
            val r = squareSize * (0.28f + 0.36f * sEase)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CANDLE_GLOW.copy(alpha = 0.20f * sFade), Color.Transparent),
                    center = toC,
                    radius = r,
                ),
                radius = r,
                center = toC,
            )
            drawCircle(
                color = BRASS_AMBER.copy(alpha = 0.28f * sFade),
                radius = squareSize * (0.24f + 0.34f * sEase),
                center = toC,
                style = Stroke(width = 1.6f),
            )
        }

        // 2. Grounded warm-umber shadow separating smoothly on the satin wood beneath the lifted piece
        val shadowAlpha = 0.28f * (0.45f + 0.55f * liftPhase)
        val shadowOffsetX = liftPx * 0.36f
        val shadowOffsetY = squareSize * 0.28f + liftPx * 0.18f
        val shadowW = squareSize * (0.56f + 0.10f * liftPhase)
        val shadowH = squareSize * (0.18f + 0.05f * liftPhase)
        drawOval(
            color = WARM_SHADOW.copy(alpha = shadowAlpha),
            topLeft = Offset(baseC.x - shadowW * 0.5f + shadowOffsetX, baseC.y + shadowOffsetY - shadowH * 0.5f),
            size = Size(shadowW, shadowH),
        )

        // 3. Weighted Staunton piece with subtle lean into travel and baize touchdown settle
        val leanDir = if (dx > 2f) 1f else if (dx < -2f) -1f else 0f
        val leanDeg = leanDir * 3.4f * liftPhase
        val settleScale = if (p < 0.88f) {
            1f + (if (piece.type == PieceType.KNIGHT) 0.095f else 0.062f) * liftPhase
        } else {
            val bt = (p - 0.88f) / 0.12f
            1f - 0.014f * sin(bt * PI).toFloat()
        }

        drawPiece(
            piece = piece,
            set = set,
            topLeft = Offset(baseC.x - squareSize * 0.5f, baseC.y - squareSize * 0.5f - liftPx),
            squareSize = squareSize,
            rotationDeg = rotationDeg + leanDeg,
            scale = settleScale,
        )
    }

    /**
     * Renders Walnut's ~860 ms heirloom OTB capture choreography at native 60–120 FPS:
     * weighted lift -> poised parlor knock -> tipping captured piece sliding softly off the board
     * + rising candlelight dust motes.
     */
    fun DrawScope.drawWalnutCapture(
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
        val ux = dx / dist
        val uy = dy / dist
        val sweepSign = if (dx >= 0f) 1f else -1f

        // Phase 1: Weighted advance (0.00..0.40)
        val advRaw = (p / 0.40f).coerceIn(0f, 1f)
        val adv = easeInOutCubic(advRaw)
        val liftPhase = sin(advRaw * PI).toFloat().coerceIn(0f, 1f)
        val maxLift = if (attacker.type == PieceType.KNIGHT) squareSize * 0.32f else squareSize * 0.16f
        val liftPx = if (p < 0.40f) maxLift * liftPhase else 0f
        val curC = if (p < 0.40f) Offset(fromC.x + dx * adv, fromC.y + dy * adv) else toC

        // 1. Subtle warm wood-polish ribbon along the attacker's path
        val trailFade = (1f - ((p - 0.34f) / 0.32f).coerceIn(0f, 1f)) * 0.55f
        if (trailFade > 0.01f && adv > 0.03f) {
            drawLine(
                color = BRASS_AMBER.copy(alpha = 0.24f * trailFade),
                start = fromC,
                end = curC,
                strokeWidth = squareSize * 0.12f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = CANDLE_GLOW.copy(alpha = 0.18f * trailFade),
                start = fromC,
                end = curC,
                strokeWidth = squareSize * 0.04f,
                cap = StrokeCap.Round,
            )
        }

        // 2. Warm parlor brass & candlelight glow on weighted touchdown (0.37..0.96)
        if (p > 0.37f) {
            val kt = ((p - 0.37f) / 0.59f).coerceIn(0f, 1f)
            val kEase = easeOutCubic(kt)
            val kFade = (1f - kt) * (1f - kt)

            val glowR = squareSize * (0.42f + 0.72f * kEase)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CANDLE_GLOW.copy(alpha = 0.30f * kFade),
                        BRASS_AMBER.copy(alpha = 0.14f * kFade),
                        Color.Transparent,
                    ),
                    center = capC,
                    radius = glowR,
                ),
                radius = glowR,
                center = capC,
            )

            // Double concentric heirloom brass rings echoing across the wood grain
            drawCircle(
                color = BRASS_AMBER.copy(alpha = 0.62f * kFade),
                radius = squareSize * (0.28f + 0.58f * kEase),
                center = capC,
                style = Stroke(width = (2.3f * (1f - kt * 0.5f)).coerceAtLeast(0.8f)),
            )
            if (kt > 0.12f) {
                val kt2 = ((kt - 0.12f) / 0.88f).coerceIn(0f, 1f)
                val kEase2 = easeOutCubic(kt2)
                drawCircle(
                    color = CREAM_SHEEN.copy(alpha = 0.30f * (1f - kt2) * (1f - kt2)),
                    radius = squareSize * (0.22f + 0.72f * kEase2),
                    center = capC,
                    style = Stroke(width = 1.2f),
                )
            }
        }

        // 3. Defender: classic OTB Staunton tip & graceful slide off the square (0.36..0.90)
        val sweepT = ((p - 0.36f) / 0.54f).coerceIn(0f, 1f)
        val defAlpha = if (p < 0.36f) 1f else (1f - sweepT * sweepT)
        if (defAlpha > 0.015f) {
            val slideEase = easeOutCubic(sweepT)
            val slideDist = squareSize * 0.68f * slideEase
            val defX = captureSquareTopLeft.x + ux * slideDist
            val defY = captureSquareTopLeft.y + uy * slideDist + squareSize * 0.06f * slideEase
            val tipDeg = sweepSign * 74f * easeOutCubic((sweepT * 1.15f).coerceIn(0f, 1f))

            // Grounded shadow beneath the tipping Staunton piece
            if (sweepT > 0.02f) {
                val dc = Offset(defX + squareSize * 0.5f, defY + squareSize * 0.5f)
                drawOval(
                    color = WARM_SHADOW.copy(alpha = 0.24f * defAlpha),
                    topLeft = Offset(dc.x - squareSize * 0.32f, dc.y + squareSize * 0.22f),
                    size = Size(squareSize * 0.64f, squareSize * 0.18f),
                )
            }

            drawPiece(
                piece = defender,
                set = set,
                topLeft = Offset(defX, defY),
                squareSize = squareSize,
                alpha = defAlpha,
                rotationDeg = defenderRotationBase + tipDeg,
                scale = 1f - 0.08f * sweepT,
            )
        }

        // 4. Attacker shadow + weighted landing with subtle baize cushion settle
        val shadowAlpha = if (p < 0.42f) 0.30f * (0.45f + 0.55f * liftPhase) else 0.16f * (1f - ((p - 0.42f) / 0.25f).coerceIn(0f, 1f))
        if (shadowAlpha > 0.01f) {
            val shW = squareSize * (0.58f + 0.12f * liftPhase)
            val shH = squareSize * (0.19f + 0.05f * liftPhase)
            drawOval(
                color = WARM_SHADOW.copy(alpha = shadowAlpha),
                topLeft = Offset(curC.x - shW * 0.5f + liftPx * 0.36f, curC.y + squareSize * 0.28f + liftPx * 0.18f - shH * 0.5f),
                size = Size(shW, shH),
            )
        }

        val settleT = ((p - 0.40f) / 0.24f).coerceIn(0f, 1f)
        val attackerScale = when {
            p < 0.40f -> 1f + (if (attacker.type == PieceType.KNIGHT) 0.11f else 0.075f) * liftPhase
            settleT < 0.45f -> 1f - 0.028f * sin((settleT / 0.45f) * PI).toFloat()
            else -> 1f + 0.012f * sin(((settleT - 0.45f) / 0.55f) * PI).toFloat()
        }
        val leanDeg = if (p < 0.40f) sweepSign * 5.2f * liftPhase else 0f

        drawPiece(
            piece = attacker,
            set = set,
            topLeft = Offset(curC.x - squareSize * 0.5f, curC.y - squareSize * 0.5f - liftPx),
            squareSize = squareSize,
            rotationDeg = attackerRotationBase + leanDeg,
            scale = attackerScale,
        )

        // 5. Ten warm parlor candlelight dust motes & golden glints drifting gently upward (0.38..1.00)
        if (p > 0.38f) {
            val mt = ((p - 0.38f) / 0.62f).coerceIn(0f, 1f)
            val mEase = easeOutCubic(mt)
            val mFade = sin(mt.coerceAtMost(0.99f) * PI).toFloat().coerceIn(0f, 1f)
            if (mFade > 0.01f) {
                val baseAngle = atan2(dy.toDouble(), dx.toDouble()).toFloat()
                for (i in 0 until 10) {
                    val a = baseAngle + (i - 4.5f) * 0.58f
                    val spread = squareSize * (0.24f + (0.48f + (i % 3) * 0.16f) * mEase)
                    val mx = capC.x + cos(a) * spread + sin(mt * 4.2f + i) * squareSize * 0.06f
                    val my = capC.y + sin(a) * spread - squareSize * (0.26f + (i % 3) * 0.08f) * mEase
                    val r = squareSize * (0.026f + (i % 3) * 0.010f) * (1f - mt * 0.35f)
                    drawCircle(
                        color = (if (i % 2 == 0) CANDLE_GLOW else CREAM_SHEEN).copy(alpha = 0.78f * mFade),
                        radius = r,
                        center = Offset(mx, my),
                    )
                }
            }
        }
    }
}
