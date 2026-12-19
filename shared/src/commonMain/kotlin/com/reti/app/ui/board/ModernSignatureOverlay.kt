package com.reti.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/**
 * Pure-Kotlin 60–120 FPS gallery-grade architectural & Swiss-horological choreography for **Modern**:
 *
 * 1. [drawModernSignatureGlide] (~220 ms) — Surgical quartic ease-out with a laser-calibrated
 *    champagne-gold guide thread (chamfered orthogonal blueprint path for Knights) and Leica-style
 *    corner calibration brackets locking quietly onto the destination square.
 * 2. [drawModernCapture] (~640 ms) — Precision vector glide into a horological aperture lock,
 *    champagne-gold diamond frame dissolution of the captured piece, and 8 razor-crisp 45° gold facets.
 */
object ModernSignatureOverlay {

    private val GOLD = Color(0xFFC5A164)
    private val GOLD_BRIGHT = Color(0xFFE7CE9B)
    private val ALABASTER = Color(0xFFF4F1EA)

    private fun easeOutQuart(t: Float): Float {
        val u = 1f - t.coerceIn(0f, 1f)
        return 1f - u * u * u * u
    }

    private fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
    }

    /** Computes Modern's crisp position curve: direct precision line, or chamfered L-corner for Knights. */
    private fun modernPos(fromC: Offset, toC: Offset, u: Float, isKnight: Boolean): Offset {
        if (!isKnight) {
            return Offset(fromC.x + (toC.x - fromC.x) * u, fromC.y + (toC.y - fromC.y) * u)
        }
        // Subtle architectural chamfer along the longer axis first, rounded cleanly through the elbow
        val dx = toC.x - fromC.x
        val dy = toC.y - fromC.y
        val corner = if (abs(dx) > abs(dy)) Offset(toC.x, fromC.y) else Offset(fromC.x, toC.y)
        val inv = 1f - u
        // Quadratic Bézier pulled softly toward the orthogonal elbow for an unmistakable precision L-glide
        val bx = inv * inv * fromC.x + 2f * inv * u * corner.x + u * u * toC.x
        val by = inv * inv * fromC.y + 2f * inv * u * corner.y + u * u * toC.y
        return Offset(bx, by)
    }

    /** Draws four Leica-style corner calibration L-brackets converging around [center]. */
    private fun DrawScope.drawCornerBrackets(
        center: Offset,
        halfExtent: Float,
        armLen: Float,
        color: Color,
        strokeWidth: Float,
    ) {
        val signs = arrayOf(
            -1f to -1f,
            1f to -1f,
            1f to 1f,
            -1f to 1f,
        )
        for ((sx, sy) in signs) {
            val cx = center.x + sx * halfExtent
            val cy = center.y + sy * halfExtent
            drawLine(color, Offset(cx, cy), Offset(cx - sx * armLen, cy), strokeWidth, StrokeCap.Square)
            drawLine(color, Offset(cx, cy), Offset(cx, cy - sy * armLen), strokeWidth, StrokeCap.Square)
        }
    }

    private fun DrawScope.drawDiamondFacet(
        center: Offset,
        radius: Float,
        color: Color,
        strokeWidth: Float = 0f,
    ) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            lineTo(center.x + radius * 0.72f, center.y)
            lineTo(center.x, center.y + radius)
            lineTo(center.x - radius * 0.72f, center.y)
            close()
        }
        if (strokeWidth > 0f) {
            drawPath(path, color, style = Stroke(width = strokeWidth))
        } else {
            drawPath(path, color)
        }
    }

    /**
     * Renders Modern's surgical 60–120 FPS signature glide for non-capture moves (~220 ms).
     */
    fun DrawScope.drawModernSignatureGlide(
        progress: Float,
        fromTopLeft: Offset,
        toTopLeft: Offset,
        piece: Piece,
        set: ChessSetSpec,
        squareSize: Float,
        rotationDeg: Float,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val glide = easeOutQuart(p)
        val isKnight = piece.type == PieceType.KNIGHT

        val fromC = Offset(fromTopLeft.x + squareSize * 0.5f, fromTopLeft.y + squareSize * 0.5f)
        val toC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val curC = modernPos(fromC, toC, glide, isKnight)

        // 1. Retracting champagne-gold architectural calibration thread
        val threadAlpha = (1f - p * p) * 0.65f
        if (threadAlpha > 0.01f) {
            val tailU = (glide - 0.58f).coerceAtLeast(0f)
            val segs = if (isKnight) 8 else 1
            for (i in 0 until segs) {
                val u0 = tailU + (glide - tailU) * (i.toFloat() / segs)
                val u1 = tailU + (glide - tailU) * ((i + 1).toFloat() / segs)
                val p0 = modernPos(fromC, toC, u0, isKnight)
                val p1 = modernPos(fromC, toC, u1, isKnight)
                drawLine(
                    color = GOLD.copy(alpha = threadAlpha * ((i + 1).toFloat() / segs)),
                    start = p0,
                    end = p1,
                    strokeWidth = 1.6f,
                    cap = StrokeCap.Round,
                )
            }
            // Tiny jewel-bearing origin tick fading away
            drawCircle(
                color = GOLD_BRIGHT.copy(alpha = threadAlpha * 0.55f),
                radius = 2.4f,
                center = fromC,
            )
        }

        // 2. Destination corner brackets smoothly snapping inward as the piece locks home
        if (p > 0.30f) {
            val lt = ((p - 0.30f) / 0.70f).coerceIn(0f, 1f)
            val lockEase = easeOutQuart(lt)
            val lockAlpha = sin(lt * PI).toFloat().coerceIn(0f, 1f) * 0.75f
            val halfExt = squareSize * (0.49f - 0.06f * lockEase)
            drawCornerBrackets(
                center = toC,
                halfExtent = halfExt,
                armLen = squareSize * 0.14f,
                color = GOLD_BRIGHT.copy(alpha = lockAlpha),
                strokeWidth = 1.55f,
            )
        }

        // 3. Gliding architectural piece with subtle optical lift
        val liftScale = 1f + 0.036f * sin(p * PI).toFloat()
        drawPiece(
            piece = piece,
            set = set,
            topLeft = Offset(curC.x - squareSize * 0.5f, curC.y - squareSize * 0.5f),
            squareSize = squareSize,
            rotationDeg = rotationDeg,
            scale = liftScale,
        )
    }

    /**
     * Renders Modern's ~640 ms gallery-grade precision capture choreography at native 60–120 FPS.
     */
    fun DrawScope.drawModernCapture(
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
        val isKnight = attacker.type == PieceType.KNIGHT
        val fromC = Offset(fromTopLeft.x + squareSize * 0.5f, fromTopLeft.y + squareSize * 0.5f)
        val toC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val capC = Offset(captureSquareTopLeft.x + squareSize * 0.5f, captureSquareTopLeft.y + squareSize * 0.5f)

        // Phase 1: Surgical glide to target (0.00..0.38)
        val approachRaw = (p / 0.38f).coerceIn(0f, 1f)
        val approach = easeInOutCubic(approachRaw)
        val curC = if (p < 0.38f) modernPos(fromC, toC, approach, isKnight) else toC

        // 1. Blueprint trajectory line + calibrated distance ticks
        val lineFade = (1f - ((p - 0.28f) / 0.30f).coerceIn(0f, 1f))
        if (lineFade > 0.01f && approach > 0.02f) {
            val segs = if (isKnight) 12 else 6
            for (i in 0 until segs) {
                val u0 = approach * (i.toFloat() / segs)
                val u1 = approach * ((i + 1).toFloat() / segs)
                val p0 = modernPos(fromC, toC, u0, isKnight)
                val p1 = modernPos(fromC, toC, u1, isKnight)
                drawLine(
                    color = GOLD.copy(alpha = 0.58f * lineFade * ((i + 1).toFloat() / segs)),
                    start = p0,
                    end = p1,
                    strokeWidth = 2.0f,
                    cap = StrokeCap.Round,
                )
            }
            // Subtle architectural ruler ticks along straight paths
            val dist = hypot((toC.x - fromC.x).toDouble(), (toC.y - fromC.y).toDouble()).toFloat()
            if (!isKnight && dist > squareSize * 1.1f) {
                val nx = -(toC.y - fromC.y) / dist
                val ny = (toC.x - fromC.x) / dist
                for (tick in 1..3) {
                    val tu = tick * 0.25f
                    if (tu <= approach) {
                        val pt = modernPos(fromC, toC, tu, false)
                        drawLine(
                            color = GOLD_BRIGHT.copy(alpha = 0.42f * lineFade),
                            start = Offset(pt.x - nx * 4f, pt.y - ny * 4f),
                            end = Offset(pt.x + nx * 4f, pt.y + ny * 4f),
                            strokeWidth = 1.2f,
                        )
                    }
                }
            }
        }

        // 2. Contact glaze & Swiss horological aperture ring (0.34..0.96)
        if (p > 0.34f) {
            val ct = ((p - 0.34f) / 0.66f).coerceIn(0f, 1f)
            val cEase = easeOutQuart(ct)
            val cFade = (1f - ct) * (1f - ct)

            // Specular champagne-gold radial sheen across the obsidian square
            val flashAlpha = (1f - (ct / 0.40f).coerceIn(0f, 1f)) * 0.32f
            if (flashAlpha > 0.01f) {
                val flashR = squareSize * (0.45f + 0.62f * cEase)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GOLD_BRIGHT.copy(alpha = flashAlpha), GOLD.copy(alpha = flashAlpha * 0.35f), Color.Transparent),
                        center = capC,
                        radius = flashR,
                    ),
                    radius = flashR,
                    center = capC,
                )
            }

            // Primary expanding horological ring + counter-rotating architectural diamond frame
            val ringR = squareSize * (0.30f + 0.68f * cEase)
            drawCircle(
                color = GOLD_BRIGHT.copy(alpha = 0.72f * cFade),
                radius = ringR,
                center = capC,
                style = Stroke(width = (2.1f * (1f - ct * 0.55f)).coerceAtLeast(0.8f)),
            )
            // Secondary subtle hairline orbit
            val outerR = squareSize * (0.42f + 0.88f * cEase)
            drawCircle(
                color = GOLD.copy(alpha = 0.34f * cFade),
                radius = outerR,
                center = capC,
                style = Stroke(width = 1.0f),
            )

            // Rotating precision square/diamond wireframe
            val frameR = squareSize * (0.34f + 0.42f * cEase)
            rotate(degrees = 45f * cEase, pivot = capC) {
                drawDiamondFacet(
                    center = capC,
                    radius = frameR,
                    color = GOLD.copy(alpha = 0.54f * cFade),
                    strokeWidth = 1.4f,
                )
            }

            // 4 Leica-shutter diagonal calibration ticks extending and retracting cleanly
            val tickInner = squareSize * (0.32f + 0.36f * cEase)
            val tickLen = squareSize * (0.20f * (1f - ct * 0.65f))
            for (k in 0 until 4) {
                val a = (k * 90f + 45f) * PI.toFloat() / 180f
                val dx = cos(a)
                val dy = sin(a)
                drawLine(
                    color = ALABASTER.copy(alpha = 0.55f * cFade),
                    start = Offset(capC.x + dx * tickInner, capC.y + dy * tickInner),
                    end = Offset(capC.x + dx * (tickInner + tickLen), capC.y + dy * (tickInner + tickLen)),
                    strokeWidth = 1.4f,
                    cap = StrokeCap.Square,
                )
            }
        }

        // 3. Captured piece compressing cleanly inside the closing aperture (0.34..0.70)
        val defT = ((p - 0.34f) / 0.36f).coerceIn(0f, 1f)
        val defAlpha = (1f - defT * defT)
        if (defAlpha > 0.015f) {
            drawPiece(
                piece = defender,
                set = set,
                topLeft = captureSquareTopLeft,
                squareSize = squareSize,
                alpha = defAlpha,
                rotationDeg = defenderRotationBase,
                scale = 1f - 0.16f * defT,
            )
        }

        // 4. Capturing piece locking into place with precision corner brackets
        val settleT = ((p - 0.38f) / 0.32f).coerceIn(0f, 1f)
        val pieceScale = if (p < 0.38f) {
            1f + 0.055f * sin(approachRaw * PI).toFloat()
        } else {
            1f + 0.025f * sin(settleT * PI).toFloat() * (1f - settleT)
        }
        drawPiece(
            piece = attacker,
            set = set,
            topLeft = Offset(curC.x - squareSize * 0.5f, curC.y - squareSize * 0.5f),
            squareSize = squareSize,
            rotationDeg = attackerRotationBase,
            scale = pieceScale,
        )

        // Closing calibration brackets on destination square (0.38..0.88)
        if (p in 0.38f..0.90f) {
            val bt = ((p - 0.38f) / 0.52f).coerceIn(0f, 1f)
            val bAlpha = sin(bt * PI).toFloat().coerceIn(0f, 1f) * 0.85f
            val bHalf = squareSize * (0.50f - 0.08f * easeOutQuart(bt))
            drawCornerBrackets(
                center = toC,
                halfExtent = bHalf,
                armLen = squareSize * 0.16f,
                color = GOLD_BRIGHT.copy(alpha = bAlpha),
                strokeWidth = 1.8f,
            )
        }

        // 5. Eight crisp champagne-gold diamond facets radiating along strict 45° axes (0.36..1.00)
        if (p > 0.36f) {
            val ft = ((p - 0.36f) / 0.64f).coerceIn(0f, 1f)
            val fEase = easeOutQuart(ft)
            val fAlpha = (1f - ft) * (1f - ft * 0.4f)
            if (fAlpha > 0.01f) {
                for (i in 0 until 8) {
                    val a = i * (PI.toFloat() / 4f)
                    val radial = squareSize * (0.28f + (if (i % 2 == 0) 0.78f else 0.56f) * fEase)
                    val fx = capC.x + cos(a) * radial
                    val fy = capC.y + sin(a) * radial
                    val r = squareSize * (if (i % 2 == 0) 0.052f else 0.036f) * (1f - ft * 0.45f)
                    drawDiamondFacet(
                        center = Offset(fx, fy),
                        radius = r,
                        color = (if (i % 2 == 0) GOLD_BRIGHT else ALABASTER).copy(alpha = 0.88f * fAlpha),
                    )
                }
            }
        }
    }
}
