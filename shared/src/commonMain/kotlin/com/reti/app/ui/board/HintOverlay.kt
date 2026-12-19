package com.reti.app.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.reti.app.chess.BoardState
import com.reti.app.chess.Side
import com.reti.app.chess.Squares
import com.reti.app.theme.ChessSetSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Isolated animated hint layer mounted only while a Puzzle Hint or Coaching Hint is active,
 * so the 8×8 board and pieces never recompose during the breathing & light-comet animations.
 *
 * Craft details:
 * - Precision breathing corner-bracket viewfinder reticle with subtle contrast shadow so it
 *   reads cleanly on both dark OLED and sunlit cream/emerald boards.
 * - Curved Bezier L-trajectories for Knight jumps and sleek luminous tapered gradient paths
 *   for direct moves, energized by a traveling pearlescent light comet.
 * - Sculpted swallowtail kite arrowhead aligned via [PathMeasure] tangent, paired with a
 *   comet-synced destination beacon ripple.
 */
@Composable
internal fun BoardHintOverlay(
    state: BoardState,
    chessSet: ChessSetSpec,
    orientation: Side,
    squarePx: Float,
    hintSquare: Int,
    hintArrow: Pair<Int, Int>?,
) {
    val enterAnim = remember { Animatable(0f) }
    LaunchedEffect(hintSquare, hintArrow) {
        enterAnim.snapTo(0f)
        enterAnim.animateTo(1f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
    }

    val infinite = rememberInfiniteTransition(label = "BoardHintPulse")
    val breathe by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "HintBreathe",
    )
    val flow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1550, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "HintFlow",
    )

    val pathMeasure = remember { PathMeasure() }

    fun sqTopLeft(sq: Int): Offset {
        val file = Squares.fileOf(sq)
        val rank = Squares.rankOf(sq)
        val col = if (orientation == Side.WHITE) file else 7 - file
        val row = if (orientation == Side.WHITE) 7 - rank else rank
        return Offset(col * squarePx, row * squarePx)
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val enter = enterAnim.value

        // 1. Puzzle single-square spotlight reticle (breathing corner brackets + dual sonar ring)
        if (hintSquare != Squares.NONE && hintArrow == null) {
            val tl = sqTopLeft(hintSquare)
            drawFocusReticle(
                topLeft = tl,
                squarePx = squarePx,
                accent = chessSet.accent,
                accentBright = chessSet.accentBright,
                breathe = breathe,
                enter = enter,
                sonarPhase = flow,
                withCornerGlints = true,
            )
        }

        // 2. Strategic Coaching Hint (origin reticle + curved/direct luminous trajectory + beacon)
        if (hintArrow != null) {
            val (fromSq, toSq) = hintArrow
            val fromTl = sqTopLeft(fromSq)
            val toTl = sqTopLeft(toSq)
            val isCaptureTarget = state.pieceAt(toSq) != null

            // Subtle architectural focus brackets around the origin piece
            drawFocusReticle(
                topLeft = fromTl,
                squarePx = squarePx,
                accent = chessSet.accent,
                accentBright = chessSet.accentBright,
                breathe = breathe,
                enter = enter,
                sonarPhase = null,
                withCornerGlints = false,
            )

            // Destination landing beacon (synced pulse when the traveling light comet arrives!)
            drawDestinationBeacon(
                topLeft = toTl,
                squarePx = squarePx,
                accent = chessSet.accent,
                accentBright = chessSet.accentBright,
                breathe = breathe,
                flow = flow,
                enter = enter,
                isCaptureTarget = isCaptureTarget,
            )

            // Luminous trajectory + traveling comet + sculpted swallowtail arrowhead
            drawCoachingTrajectory(
                fromSq = fromSq,
                toSq = toSq,
                fromTl = fromTl,
                toTl = toTl,
                squarePx = squarePx,
                accent = chessSet.accent,
                accentBright = chessSet.accentBright,
                enter = enter,
                flow = flow,
                pathMeasure = pathMeasure,
            )
        }
    }
}

private fun DrawScope.drawFocusReticle(
    topLeft: Offset,
    squarePx: Float,
    accent: Color,
    accentBright: Color,
    breathe: Float,
    enter: Float,
    sonarPhase: Float?,
    withCornerGlints: Boolean,
) {
    val cx = topLeft.x + squarePx * 0.5f
    val cy = topLeft.y + squarePx * 0.5f
    val center = Offset(cx, cy)

    // Soft ambient radial spotlight glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.24f + 0.08f * breathe) * enter),
                accent.copy(alpha = 0.06f * enter),
                Color.Transparent,
            ),
            center = center,
            radius = squarePx * 0.64f,
        ),
        radius = squarePx * 0.64f,
        center = center,
    )

    // Optional expanding sonar halo ring (Puzzle Hint spotlight)
    if (sonarPhase != null) {
        val ringR = squarePx * (0.30f + sonarPhase * 0.34f)
        val ringAlpha = sin(sonarPhase * PI).toFloat().coerceIn(0f, 1f) * 0.58f * enter
        drawCircle(
            color = Color.Black.copy(alpha = ringAlpha * 0.35f),
            radius = ringR,
            center = center,
            style = Stroke(width = 4.2f),
        )
        drawCircle(
            color = accentBright.copy(alpha = ringAlpha),
            radius = ringR,
            center = center,
            style = Stroke(width = 2.0f),
        )
    }

    // Four precision corner-bracket L-ticks that gently breathe inward & outward
    val inset = squarePx * (0.105f - breathe * 0.025f + (1f - enter) * 0.12f)
    val arm = squarePx * 0.21f
    val x0 = topLeft.x + inset
    val y0 = topLeft.y + inset
    val x1 = topLeft.x + squarePx - inset
    val y1 = topLeft.y + squarePx - inset

    val brackets = Path().apply {
        // Top-left
        moveTo(x0, y0 + arm); lineTo(x0, y0); lineTo(x0 + arm, y0)
        // Top-right
        moveTo(x1 - arm, y0); lineTo(x1, y0); lineTo(x1, y0 + arm)
        // Bottom-right
        moveTo(x1, y1 - arm); lineTo(x1, y1); lineTo(x1 - arm, y1)
        // Bottom-left
        moveTo(x0 + arm, y1); lineTo(x0, y1); lineTo(x0, y1 - arm)
    }

    val strokeCore = (squarePx * 0.056f).coerceIn(2.6f, 4.6f)
    // Dark contrast halo beneath brackets so they stand out crisply on light & dark squares alike
    drawPath(
        path = brackets,
        color = Color.Black.copy(alpha = 0.32f * enter),
        style = Stroke(width = strokeCore + 3.0f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = brackets,
        color = accent.copy(alpha = 0.96f * enter),
        style = Stroke(width = strokeCore, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = brackets,
        color = Color.White.copy(alpha = (0.36f + 0.16f * breathe) * enter),
        style = Stroke(width = strokeCore * 0.38f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    if (withCornerGlints) {
        val glintR = squarePx * (0.048f + 0.018f * breathe) * enter
        drawMicroDiamond(Offset(x0, y0), glintR, accentBright.copy(alpha = 0.92f * enter))
        drawMicroDiamond(Offset(x1, y0), glintR, accentBright.copy(alpha = 0.92f * enter))
        drawMicroDiamond(Offset(x1, y1), glintR, accentBright.copy(alpha = 0.92f * enter))
        drawMicroDiamond(Offset(x0, y1), glintR, accentBright.copy(alpha = 0.92f * enter))
    }
}

private fun DrawScope.drawDestinationBeacon(
    topLeft: Offset,
    squarePx: Float,
    accent: Color,
    accentBright: Color,
    breathe: Float,
    flow: Float,
    enter: Float,
    isCaptureTarget: Boolean,
) {
    val center = Offset(topLeft.x + squarePx * 0.5f, topLeft.y + squarePx * 0.5f)

    // Warm landing aura on the destination square
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentBright.copy(alpha = (0.30f + 0.10f * breathe) * enter),
                accent.copy(alpha = 0.12f * enter),
                Color.Transparent,
            ),
            center = center,
            radius = squarePx * 0.56f,
        ),
        radius = squarePx * 0.56f,
        center = center,
    )

    // Arrival ripple blooms cleanly when the traveling light comet reaches the destination!
    val impactWindow = ((flow - 0.66f) / 0.34f).coerceIn(0f, 1f)
    if (impactWindow > 0f && enter > 0.7f) {
        val rippleR = squarePx * (0.18f + impactWindow * 0.38f)
        val rippleA = (1f - impactWindow) * 0.72f
        drawCircle(
            color = accentBright.copy(alpha = rippleA),
            radius = rippleR,
            center = center,
            style = Stroke(width = 2.6f * (1f - impactWindow * 0.45f)),
        )
    }

    if (isCaptureTarget) {
        // Capture destination: subtle outer ring framing the enemy piece without covering it
        val r = squarePx * (0.42f + breathe * 0.02f) * enter
        drawCircle(
            color = Color.Black.copy(alpha = 0.28f * enter),
            radius = r,
            center = center,
            style = Stroke(width = 4.6f),
        )
        drawCircle(
            color = accentBright.copy(alpha = 0.88f * enter),
            radius = r,
            center = center,
            style = Stroke(width = 2.2f),
        )
    } else {
        // Empty destination: refined double target ring + jewel diamond center
        val rOuter = squarePx * (0.28f + breathe * 0.025f) * enter
        drawCircle(
            color = Color.Black.copy(alpha = 0.22f * enter),
            radius = rOuter,
            center = center,
            style = Stroke(width = 3.8f),
        )
        drawCircle(
            color = accent.copy(alpha = 0.78f * enter),
            radius = rOuter,
            center = center,
            style = Stroke(width = 1.9f),
        )
        drawMicroDiamond(center, squarePx * 0.068f * enter, accentBright.copy(alpha = 0.92f * enter))
    }
}

private fun DrawScope.drawCoachingTrajectory(
    fromSq: Int,
    toSq: Int,
    fromTl: Offset,
    toTl: Offset,
    squarePx: Float,
    accent: Color,
    accentBright: Color,
    enter: Float,
    flow: Float,
    pathMeasure: PathMeasure,
) {
    val startCenter = Offset(fromTl.x + squarePx * 0.5f, fromTl.y + squarePx * 0.5f)
    val endCenter = Offset(toTl.x + squarePx * 0.5f, toTl.y + squarePx * 0.5f)
    val dx = endCenter.x - startCenter.x
    val dy = endCenter.y - startCenter.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
    if (dist < 4f) return

    val df = Squares.fileOf(toSq) - Squares.fileOf(fromSq)
    val dr = Squares.rankOf(toSq) - Squares.rankOf(fromSq)
    val isKnightJump = (abs(df) == 2 && abs(dr) == 1) || (abs(df) == 1 && abs(dr) == 2)

    // Construct exact trajectory: graceful curved L-arc for Knights, razor-clean vector for all others
    val fullPath = Path()
    if (isKnightJump) {
        // Curve along the long leg first so the Knight clearly arcs around blocking pieces!
        val control = if (abs(dx) > abs(dy)) {
            Offset(endCenter.x, startCenter.y)
        } else {
            Offset(startCenter.x, endCenter.y)
        }
        val toCtrl = Offset(control.x - startCenter.x, control.y - startCenter.y)
        val toCtrlLen = hypot(toCtrl.x.toDouble(), toCtrl.y.toDouble()).toFloat().coerceAtLeast(1f)
        val startPt = Offset(
            startCenter.x + (toCtrl.x / toCtrlLen) * squarePx * 0.24f,
            startCenter.y + (toCtrl.y / toCtrlLen) * squarePx * 0.24f,
        )
        val fromCtrl = Offset(endCenter.x - control.x, endCenter.y - control.y)
        val fromCtrlLen = hypot(fromCtrl.x.toDouble(), fromCtrl.y.toDouble()).toFloat().coerceAtLeast(1f)
        val endPt = Offset(
            endCenter.x - (fromCtrl.x / fromCtrlLen) * squarePx * 0.24f,
            endCenter.y - (fromCtrl.y / fromCtrlLen) * squarePx * 0.24f,
        )
        fullPath.moveTo(startPt.x, startPt.y)
        fullPath.quadraticTo(control.x, control.y, endPt.x, endPt.y)
    } else {
        val ux = dx / dist
        val uy = dy / dist
        val startPt = Offset(startCenter.x + ux * squarePx * 0.24f, startCenter.y + uy * squarePx * 0.24f)
        val endPt = Offset(endCenter.x - ux * squarePx * 0.24f, endCenter.y - uy * squarePx * 0.24f)
        fullPath.moveTo(startPt.x, startPt.y)
        fullPath.lineTo(endPt.x, endPt.y)
    }

    pathMeasure.setPath(fullPath, forceClosed = false)
    val totalLen = pathMeasure.length
    if (totalLen <= 2f) return

    val drawnLen = (totalLen * enter).coerceAtLeast(1f)
    val headLen = squarePx * 0.27f
    val shaftTrim = (drawnLen - headLen * 0.45f).coerceAtLeast(1f)

    val shaftPath = Path()
    pathMeasure.getSegment(0f, shaftTrim, shaftPath, startWithMoveTo = true)

    val baseWidth = (squarePx * 0.088f).coerceIn(3.5f, 7.2f)

    // Layer A: Subtle dark drop-shadow floating the ribbon cleanly over every board palette
    drawPath(
        path = shaftPath,
        color = Color.Black.copy(alpha = 0.26f * enter),
        style = Stroke(width = baseWidth + 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Layer B: Soft outer luminous bloom
    drawPath(
        path = shaftPath,
        color = accent.copy(alpha = 0.26f * enter),
        style = Stroke(width = baseWidth * 2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Layer C: Tapered gradient luminous core (builds intensity smoothly toward destination)
    val spineBrush = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = 0.45f * enter),
            accent.copy(alpha = 0.92f * enter),
            accentBright.copy(alpha = 0.98f * enter),
        ),
        start = startCenter,
        end = endCenter,
    )
    drawPath(
        path = shaftPath,
        brush = spineBrush,
        style = Stroke(width = baseWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )

    // Layer D: Traveling pearlescent light comet racing from origin -> destination!
    if (enter > 0.72f) {
        val travel = (flow / 0.74f).coerceIn(0f, 1f)
        if (travel < 1f) {
            val cometHead = travel * drawnLen
            val cometTail = (cometHead - totalLen * 0.28f).coerceAtLeast(0f)
            val cometAlpha = sin(travel * PI).toFloat().coerceIn(0f, 1f)
            if (cometHead - cometTail > 2f && cometAlpha > 0.02f) {
                val cometPath = Path()
                pathMeasure.getSegment(cometTail, cometHead, cometPath, startWithMoveTo = true)
                drawPath(
                    path = cometPath,
                    color = Color.White.copy(alpha = 0.78f * cometAlpha),
                    style = Stroke(width = baseWidth * 0.56f, cap = StrokeCap.Round),
                )
                val headPos = pathMeasure.getPosition(cometHead)
                if (headPos != Offset.Unspecified) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.95f * cometAlpha),
                                accentBright.copy(alpha = 0.55f * cometAlpha),
                                Color.Transparent,
                            ),
                            center = headPos,
                            radius = baseWidth * 1.45f,
                        ),
                        radius = baseWidth * 1.45f,
                        center = headPos,
                    )
                }
            }
        }
    }

    // Layer E: Sculpted swept-back swallowtail kite arrowhead aligned with exact curve tangent!
    val tipPos = pathMeasure.getPosition(drawnLen)
    val tangent = pathMeasure.getTangent(drawnLen)
    if (tipPos != Offset.Unspecified && tangent != Offset.Unspecified &&
        (tangent.x != 0f || tangent.y != 0f)
    ) {
        val angle = atan2(tangent.y.toDouble(), tangent.x.toDouble())
        val ux = cos(angle).toFloat()
        val uy = sin(angle).toFloat()
        val px = -uy
        val py = ux

        // Push tip slightly forward into the destination beacon
        val tip = Offset(tipPos.x + ux * headLen * 0.36f, tipPos.y + uy * headLen * 0.36f)
        val wingHalfW = squarePx * 0.175f
        val wingBack = headLen * 1.05f
        val notchBack = headLen * 0.68f

        val leftWing = Offset(tip.x - ux * wingBack + px * wingHalfW, tip.y - uy * wingBack + py * wingHalfW)
        val rightWing = Offset(tip.x - ux * wingBack - px * wingHalfW, tip.y - uy * wingBack - py * wingHalfW)
        val notch = Offset(tip.x - ux * notchBack, tip.y - uy * notchBack)

        val kitePath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(leftWing.x, leftWing.y)
            lineTo(notch.x, notch.y)
            lineTo(rightWing.x, rightWing.y)
            close()
        }

        // Shadow under kite head
        drawPath(
            path = kitePath,
            color = Color.Black.copy(alpha = 0.32f * enter),
            style = Stroke(width = 3.8f, join = StrokeJoin.Round),
        )
        // Rich accent-bright metallic fill
        drawPath(
            path = kitePath,
            brush = Brush.linearGradient(
                colors = listOf(accent, accentBright),
                start = notch,
                end = tip,
            ),
            style = Fill,
        )
        // Razor luminous edge highlight
        drawPath(
            path = kitePath,
            color = Color.White.copy(alpha = 0.65f * enter),
            style = Stroke(width = 1.35f, join = StrokeJoin.Round),
        )
    }
}

private fun DrawScope.drawMicroDiamond(center: Offset, radius: Float, color: Color) {
    if (radius <= 0.5f) return
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color = color, style = Fill)
}
