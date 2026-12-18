package com.reti.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.ChessSets
import com.reti.app.theme.FableExpression
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.theme.RetiType
import com.reti.app.ui.GameEndAnimation
import com.reti.app.ui.GameEndKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Translucent ~2.8-second theme-specific end-of-game animation sweeping over the finished board.
 *
 * Keeps the final board position softly visible underneath while delivering bespoke Victory,
 * Defeat, and Draw choreography tailored to every one of Reti's five tables.
 */
@Composable
fun GameEndOverlay(
    anim: GameEndAnimation,
    onDismiss: () -> Unit,
) {
    val set = remember(anim.setId) { ChessSets.of(anim.setId) }
    val type = RetiType.current
    val progress = remember(anim.nonce) { Animatable(0f) }

    LaunchedEffect(anim.nonce) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2800, easing = LinearEasing),
        )
        onDismiss()
    }

    val p = progress.value
    val envelope = when {
        p < 0.12f -> (p / 0.12f).coerceIn(0f, 1f)
        p > 0.84f -> ((1f - p) / 0.16f).coerceIn(0f, 1f)
        else -> 1f
    }
    val bannerAlpha = ((p - 0.18f) / 0.18f).coerceIn(0f, 1f) * envelope
    val bannerLift = (1f - ((p - 0.18f) / 0.22f).coerceIn(0f, 1f)) * 28f
    val displaySide = anim.winnerSide ?: Side.WHITE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(envelope)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        set.bg.copy(alpha = 0.72f),
                        set.bg.copy(alpha = 0.42f),
                    ),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (p >= 0.24f) onDismiss() },
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (set.id) {
                ChessSetId.MODERN -> drawModernEnd(p, anim.kind, displaySide, set)
                ChessSetId.WASHI -> drawWashiEnd(p, anim.kind, displaySide, set)
                ChessSetId.WALNUT -> drawWalnutEnd(p, anim.kind, displaySide, set)
                ChessSetId.RONIN -> drawRoninEnd(p, anim.kind, displaySide, set)
                ChessSetId.FABLE -> drawFableEnd(p, anim.kind, displaySide, set)
            }
        }

        // Refined floating outcome title pill anchored cleanly below center
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 248.dp, start = 28.dp, end = 28.dp)
                .graphicsLayer {
                    alpha = bannerAlpha
                    translationY = bannerLift
                }
                .clip(RoundedCornerShape(14.dp))
                .background(set.surfaceElev.copy(alpha = 0.94f))
                .border(
                    width = if (anim.kind == GameEndKind.VICTORY) 1.5.dp else 1.dp,
                    color = if (anim.kind == GameEndKind.VICTORY) set.accent else set.hairline,
                    shape = RoundedCornerShape(14.dp),
                )
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = anim.title,
                style = type.sheetTitle.copy(
                    color = when (anim.kind) {
                        GameEndKind.VICTORY -> set.accent
                        GameEndKind.DEFEAT -> set.ink
                        GameEndKind.DRAW -> set.inkSoft
                    },
                ),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = anim.subtitle,
                style = type.mono,
                textAlign = TextAlign.Center,
            )
        }
    }
}

// =============================================================================
// 1. MODERN — Precision Champagne-Gold Geometric Rays / Fracture / Symmetry
// =============================================================================

private fun DrawScope.drawModernEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f
    val ease = 1f - (1f - (p / 0.45f).coerceIn(0f, 1f)) * (1f - (p / 0.45f).coerceIn(0f, 1f))

    when (kind) {
        GameEndKind.VICTORY -> {
            // Aperture flash + precision rotating octagon + golden geometric rays + diamond shards
            val flash = (1f - (p / 0.24f).coerceIn(0f, 1f))
            if (flash > 0f) {
                drawCircle(set.accentBright.copy(alpha = 0.22f * flash), unit * (0.4f + (1f - flash) * 1.15f), Offset(cx, cy))
            }
            for (i in 0 until 20) {
                val a = (i / 20f) * 2f * PI.toFloat() + p * 0.45f
                val r0 = unit * 0.42f
                val r1 = unit * (0.85f + 0.48f * ease)
                drawLine(
                    color = set.accent.copy(alpha = (0.18f + 0.16f * (i % 2)) * ease),
                    start = Offset(cx + cos(a) * r0, cy + sin(a) * r0),
                    end = Offset(cx + cos(a) * r1, cy + sin(a) * r1),
                    strokeWidth = if (i % 2 == 0) 2.4f else 1.2f,
                    cap = StrokeCap.Round,
                )
            }
            drawOctagon(Offset(cx, cy), unit * 0.84f * ease, p * 18f, set.accent.copy(alpha = 0.48f * ease), strokeWidth = 1.8f)
            drawCircle(set.accent.copy(alpha = 0.72f * ease), unit * 0.72f * ease, Offset(cx, cy), style = Stroke(2.8f))
            drawCircle(set.accentBright.copy(alpha = 0.36f * ease), unit * 0.96f * ease, Offset(cx, cy), style = Stroke(1.4f))
            for (i in 0 until 12) {
                val a = i * 0.52f + p * 1.4f
                val d = unit * (0.52f + 0.55f * p)
                val sx = cx + cos(a) * d
                val sy = cy + sin(a) * d
                drawDiamond(Offset(sx, sy), 6f * (1f - p * 0.4f), set.accentBright.copy(alpha = 0.85f * (1f - p * 0.4f)))
            }
            val pieceSz = unit * 1.04f
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f - sin(p * PI).toFloat() * 14f), pieceSz)
        }

        GameEndKind.DEFEAT -> {
            val tilt = ease * 78f
            val split = ease * 14f
            val r = unit * 0.72f
            drawArc(set.muted.copy(alpha = 0.55f), 25f + p * 35f, 130f, false, Offset(cx - r + split, cy - r), Size(r * 2f, r * 2f), style = Stroke(2.2f))
            drawArc(set.muted.copy(alpha = 0.38f), 205f - p * 30f, 115f, false, Offset(cx - r - split, cy - r), Size(r * 2f, r * 2f), style = Stroke(1.8f))
            for (i in 0 until 10) {
                val dx = cx + cos(i * 1.7f) * unit * 0.78f
                val dy = cy - unit * 0.4f + ((p * 0.85f + i * 0.13f) % 1f) * unit * 1.15f
                drawCircle(set.muted.copy(alpha = 0.36f), 2.4f, Offset(dx, dy))
            }
            val pieceSz = unit * 0.96f
            drawPiece(Piece(side.opposite(), PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.48f), pieceSz, rotationDeg = tilt)
        }

        GameEndKind.DRAW -> {
            val r = unit * 0.76f * ease
            drawArc(set.accent.copy(alpha = 0.75f), -90f + p * 60f, 155f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(2.8f, cap = StrokeCap.Round))
            drawArc(set.inkSoft.copy(alpha = 0.55f), 90f - p * 60f, 155f, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(2.8f, cap = StrokeCap.Round))
            drawLine(set.accent.copy(alpha = 0.55f * ease), Offset(cx - unit * 0.72f * ease, cy + unit * 0.46f), Offset(cx + unit * 0.72f * ease, cy + unit * 0.46f), 2.2f, StrokeCap.Round)
            drawBalancedPair(cx, cy, unit, PieceType.KING, set)
        }
    }
}

// =============================================================================
// 2. WASHI — Sumi-e Brush Ensō & Vermilion Hanko / Autumn Maple Leaves / Harmony
// =============================================================================

private fun DrawScope.drawWashiEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f

    when (kind) {
        GameEndKind.VICTORY -> {
            val sweep = ((p - 0.04f) / 0.42f).coerceIn(0f, 1f) * 336f
            val r = unit * 0.84f
            drawArc(Color(0xFF24211E).copy(alpha = 0.86f), -108f, sweep, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(13f, cap = StrokeCap.Round))
            drawArc(Color(0xFF24211E).copy(alpha = 0.25f), -102f, sweep * 0.9f, false, Offset(cx - r + 5f, cy - r + 5f), Size((r - 5f) * 2f, (r - 5f) * 2f), style = Stroke(5f, cap = StrokeCap.Round))

            // Drifting antique gold leaf flecks
            for (i in 0 until 18) {
                val fx = cx + cos(i * 1.9f + p * 1.6f) * unit * (0.45f + (i % 4) * 0.22f)
                val fy = cy + sin(i * 2.1f - p * 1.3f) * unit * (0.35f + (i % 3) * 0.24f)
                rotate(p * 140f + i * 35f, Offset(fx, fy)) {
                    drawRect(Color(0xFFC29B59).copy(alpha = 0.70f), Offset(fx - 4f, fy - 4f), Size(8f, 8f))
                }
            }

            val pieceSz = unit * 1.02f
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f), pieceSz)

            // Crisp vermilion hanko chop seal slamming into the upper-right with calligraphy strokes!
            val sealT = ((p - 0.34f) / 0.16f).coerceIn(0f, 1f)
            if (sealT > 0f) {
                val sc = 1.6f - 0.6f * sealT
                val sz = unit * 0.30f * sc
                val sealCx = cx + unit * 0.66f
                val sealCy = cy - unit * 0.50f
                val sx = sealCx - sz * 0.5f
                val sy = sealCy - sz * 0.5f
                if (sealT > 0.85f) {
                    val ripple = ((p - 0.48f) / 0.25f).coerceIn(0f, 1f)
                    drawCircle(Color(0xFFB3302A).copy(alpha = 0.42f * (1f - ripple)), sz * (0.65f + ripple * 0.55f), Offset(sealCx, sealCy), style = Stroke(2.4f))
                }
                drawRoundRect(Color(0xFFB3302A).copy(alpha = 0.94f * sealT), Offset(sx, sy), Size(sz, sz), CornerRadius(5f, 5f))
                drawRoundRect(Color(0xFFF5F0E6).copy(alpha = 0.88f * sealT), Offset(sx + 4.5f, sy + 4.5f), Size(sz - 9f, sz - 9f), CornerRadius(3f, 3f), style = Stroke(2f))
                // Stylized carved seal brush strokes inside the hanko chop
                val inkW = Color(0xFFF5F0E6).copy(alpha = 0.88f * sealT)
                drawLine(inkW, Offset(sx + sz * 0.30f, sy + sz * 0.34f), Offset(sx + sz * 0.70f, sy + sz * 0.34f), 2.2f, StrokeCap.Round)
                drawLine(inkW, Offset(sx + sz * 0.50f, sy + sz * 0.28f), Offset(sx + sz * 0.50f, sy + sz * 0.72f), 2.2f, StrokeCap.Round)
                drawLine(inkW, Offset(sx + sz * 0.32f, sy + sz * 0.64f), Offset(sx + sz * 0.68f, sy + sz * 0.56f), 2.0f, StrokeCap.Round)
            }
        }

        GameEndKind.DEFEAT -> {
            val bow = ((p / 0.45f).coerceIn(0f, 1f)) * 28f
            val pieceSz = unit * 0.96f
            drawPiece(Piece(side.opposite(), PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.48f), pieceSz, rotationDeg = bow)
            for (i in 0 until 10) {
                val lx = cx - unit * 1.05f + ((p * 0.95f + i * 0.13f) % 1.2f) * unit * 2.0f + sin(p * 8f + i) * 24f
                val ly = cy - unit * 0.95f + ((p * 0.85f + i * 0.17f) % 1.15f) * unit * 1.85f
                rotate(p * 220f + i * 44f, Offset(lx, ly)) {
                    drawOval(Color(0xFFB3302A).copy(alpha = 0.78f), Offset(lx - 9f, ly - 4.5f), Size(18f, 9f))
                }
            }
        }

        GameEndKind.DRAW -> {
            val sweep = ((p / 0.42f).coerceIn(0f, 1f)) * 165f
            val r = unit * 0.82f
            drawArc(Color(0xFF24211E).copy(alpha = 0.72f), -90f, sweep, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(8f, cap = StrokeCap.Round))
            drawArc(Color(0xFF9C7638).copy(alpha = 0.72f), 90f, sweep, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(8f, cap = StrokeCap.Round))
            drawBalancedPair(cx, cy, unit, PieceType.KNIGHT, set)
        }
    }
}

// =============================================================================
// 3. WALNUT — Warm Parlor Hearth Embers / Tipping Staunton King / Facing Knights
// =============================================================================

private fun DrawScope.drawWalnutEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f
    val ease = (p / 0.40f).coerceIn(0f, 1f)

    when (kind) {
        GameEndKind.VICTORY -> {
            drawCircle(
                Brush.radialGradient(listOf(set.accent.copy(alpha = 0.34f * ease), Color.Transparent), Offset(cx, cy), unit * 1.45f),
                unit * 1.45f,
                Offset(cx, cy),
            )
            for (i in 0 until 28) {
                val drift = (p * 1.35f + i * 0.11f) % 1f
                val ex = cx + sin(i * 2.5f + p * 3.4f) * unit * 1.15f
                val ey = cy + unit * 0.90f - drift * unit * 2.0f
                val a = sin(drift * PI).toFloat().coerceIn(0f, 1f) * 0.78f
                drawCircle(Color(0xFFF3C677).copy(alpha = a), 2.5f + (i % 3) * 1.4f, Offset(ex, ey))
            }
            drawCircle(set.accent.copy(alpha = 0.78f * ease), unit * 0.80f * ease, Offset(cx, cy), style = Stroke(3.2f))
            drawCircle(set.accentBright.copy(alpha = 0.42f * ease), unit * 0.90f * ease, Offset(cx, cy), style = Stroke(1.6f))
            for (k in 0 until 4) {
                val ka = k * (PI.toFloat() * 0.5f)
                drawDiamond(Offset(cx + cos(ka) * unit * 0.85f * ease, cy + sin(ka) * unit * 0.85f * ease), 5.5f * ease, set.accentBright.copy(alpha = 0.9f))
            }
            val pieceSz = unit * 1.06f
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f), pieceSz)
        }

        GameEndKind.DEFEAT -> {
            val tableY = cy + unit * 0.42f
            drawLine(set.accentHairline, Offset(cx - unit * 1.1f, tableY), Offset(cx + unit * 1.1f, tableY), 3f)
            val roll = ((p - 0.10f) / 0.55f).coerceIn(0f, 1f)
            val pieceSz = unit * 0.96f
            drawPiece(
                Piece(side.opposite(), PieceType.KING),
                set,
                Offset(cx - pieceSz * 0.5f + roll * unit * 0.28f, tableY - pieceSz * 0.84f),
                pieceSz,
                rotationDeg = (roll * 88f).coerceAtMost(88f),
            )
            // Soft tabletop dust puff right as the King settles onto its side
            if (roll > 0.72f) {
                val puff = ((roll - 0.72f) / 0.28f).coerceIn(0f, 1f)
                drawCircle(set.muted.copy(alpha = 0.28f * (1f - puff)), 10f + puff * 26f, Offset(cx + unit * 0.52f, tableY - 6f - puff * 10f))
            }
        }

        GameEndKind.DRAW -> {
            drawCircle(
                Brush.radialGradient(listOf(set.accent.copy(alpha = 0.22f * ease), Color.Transparent), Offset(cx, cy), unit * 1.2f),
                unit * 1.2f,
                Offset(cx, cy),
            )
            drawBalancedPair(cx, cy, unit, PieceType.KNIGHT, set)
        }
    }
}

// =============================================================================
// 4. FABLE — Sunlit Storybook Confetti / Dizzy King / Rainbow Friends Draw
// =============================================================================

private fun DrawScope.drawFableEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f

    when (kind) {
        GameEndKind.VICTORY -> {
            val cols = listOf(Color(0xFFE59B38), Color(0xFF83B27A), Color(0xFFE05A52), Color(0xFFF3C969), Color(0xFF5D8BD4))
            for (i in 0 until 30) {
                val a = i * 2.39996f
                val d = unit * (0.34f + (i % 5) * 0.24f) * (p * 1.6f).coerceAtMost(1.1f)
                val sx = cx + cos(a + p * 0.9f) * d
                val sy = cy + sin(a + p * 0.9f) * d + p * p * unit * 0.30f
                drawStar8(Offset(sx, sy), 7f + (i % 3) * 3f, cols[i % cols.size].copy(alpha = 0.9f))
            }
            val hop = abs(sin(p * PI * 4.0)).toFloat() * unit * 0.28f
            val pieceSz = unit * 1.06f
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.45f - hop), pieceSz, rotationDeg = sin(p * PI * 4.0).toFloat() * 8f, fableExpression = FableExpression.NORMAL)
            // Cheerful bouncing storybook crown glint overhead
            drawStar8(Offset(cx, cy - pieceSz * 0.62f - hop * 1.18f), 14f, Color(0xFFF3C969).copy(alpha = 0.94f))
        }

        GameEndKind.DEFEAT -> {
            val pieceSz = unit * 1.02f
            drawPiece(Piece(side.opposite(), PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.46f), pieceSz, rotationDeg = sin(p * PI * 5.0).toFloat() * 16f, fableExpression = FableExpression.DAZED)
            for (i in 0 until 4) {
                val a = p * 7.5f + i * (PI.toFloat() * 0.5f)
                drawStar8(Offset(cx + cos(a) * unit * 0.54f, cy - unit * 0.52f + sin(a) * unit * 0.15f), 11f, Color(0xFFF3C969))
            }
            drawCloudPuff(Offset(cx - unit * 0.78f, cy + unit * 0.34f - sin(p * PI * 2.0).toFloat() * 6f), 18f, Color.White.copy(alpha = 0.76f))
            drawCloudPuff(Offset(cx + unit * 0.78f, cy + unit * 0.32f + sin(p * PI * 2.0).toFloat() * 6f), 16f, Color.White.copy(alpha = 0.72f))
        }

        GameEndKind.DRAW -> {
            // Cheerful pastel rainbow arc with fluffy storybook clouds over both hopping Kings!
            val rainbow = listOf(Color(0xFFEA6B5C), Color(0xFFF5C443), Color(0xFF83B27A), Color(0xFF66BFE0))
            val sweep = ((p / 0.40f).coerceIn(0f, 1f)) * 180f
            for ((idx, col) in rainbow.withIndex()) {
                val r = unit * (1.02f - idx * 0.08f)
                drawArc(col.copy(alpha = 0.72f), 180f, sweep, false, Offset(cx - r, cy - r + unit * 0.15f), Size(r * 2f, r * 2f), style = Stroke(8f, cap = StrokeCap.Round))
            }
            val cloudAlpha = ((p - 0.18f) / 0.25f).coerceIn(0f, 1f) * 0.90f
            if (cloudAlpha > 0f) {
                drawCloudPuff(Offset(cx - unit * 0.92f, cy + unit * 0.16f), 22f, Color.White.copy(alpha = cloudAlpha))
                drawCloudPuff(Offset(cx + unit * 0.92f, cy + unit * 0.16f), 22f, Color.White.copy(alpha = cloudAlpha))
            }
            val hop = abs(sin(p * PI * 3.0)).toFloat() * unit * 0.16f
            val sz = unit * 0.80f
            drawPiece(Piece(Side.WHITE, PieceType.KING), set, Offset(cx - sz * 1.02f, cy - sz * 0.42f - hop), sz)
            drawPiece(Piece(Side.BLACK, PieceType.KING), set, Offset(cx + sz * 0.02f, cy - sz * 0.42f - hop), sz)
        }
    }
}

// =============================================================================
// 5. RONIN — Samurai Katana Cross-Slash & Sakura Storm / Wind Dusk / Crossed Blades
// =============================================================================

private fun DrawScope.drawRoninEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f
    val gold = Color(0xFFD9AE54)

    when (kind) {
        GameEndKind.VICTORY -> {
            val grow = (p / 0.36f).coerceIn(0f, 1f)
            drawCircle(
                Brush.radialGradient(listOf(gold.copy(alpha = 0.36f * grow), Color(0xFF2E6B4E).copy(alpha = 0.14f * grow), Color.Transparent), Offset(cx, cy), unit * 1.48f),
                unit * 1.48f,
                Offset(cx, cy),
            )
            // Twin luminous diagonal katana cross-slash ribbons sweeping across the board!
            val s1 = ((p - 0.05f) / 0.22f).coerceIn(0f, 1f)
            val f1 = (1f - ((p - 0.30f) / 0.28f).coerceIn(0f, 1f))
            if (s1 > 0f && f1 > 0f) {
                val x0 = cx - unit * 1.25f; val y0 = cy + unit * 0.72f
                val x1 = x0 + unit * 2.50f * s1; val y1 = y0 - unit * 1.44f * s1
                drawLine(gold.copy(alpha = 0.70f * f1), Offset(x0, y0), Offset(x1, y1), 18f * f1, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.96f * f1), Offset(x0, y0), Offset(x1, y1), 8f * f1, StrokeCap.Round)
            }
            val s2 = ((p - 0.16f) / 0.22f).coerceIn(0f, 1f)
            val f2 = (1f - ((p - 0.40f) / 0.28f).coerceIn(0f, 1f))
            if (s2 > 0f && f2 > 0f) {
                val x0 = cx + unit * 1.25f; val y0 = cy + unit * 0.72f
                val x1 = x0 - unit * 2.50f * s2; val y1 = y0 - unit * 1.44f * s2
                drawLine(Color(0xFFB9382C).copy(alpha = 0.62f * f2), Offset(x0, y0), Offset(x1, y1), 18f * f2, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.96f * f2), Offset(x0, y0), Offset(x1, y1), 8f * f2, StrokeCap.Round)
            }

            // Shockwave ring bursting from the twin katana cross-slash impact!
            val shock = ((p - 0.24f) / 0.36f).coerceIn(0f, 1f)
            if (shock > 0f && shock < 1f) {
                drawCircle(gold.copy(alpha = 0.70f * (1f - shock)), unit * (0.28f + shock * 1.18f), Offset(cx, cy), style = Stroke(5.5f * (1f - shock)))
            }

            // Golden imperial samurai crest rings + swirling cherry-blossom storm!
            drawCircle(gold.copy(alpha = 0.84f * grow), unit * 0.86f * grow, Offset(cx, cy), style = Stroke(3.6f))
            drawCircle(Color(0xFF2E6B4E).copy(alpha = 0.46f * grow), unit * 0.96f * grow, Offset(cx, cy), style = Stroke(1.8f))
            for (i in 0 until 34) {
                val ph = i * 1.618f
                val px = ((ph * 0.37f + p * (0.65f + (i % 4) * 0.14f)) % 1.2f - 0.1f) * size.width
                val py = ((ph * 0.51f + p * (0.28f + (i % 3) * 0.10f)) % 0.88f) * size.height + sin(p * 8f + ph) * 20f
                rotate(p * 300f + i * 47f, Offset(px, py)) {
                    drawOval((if (i % 3 == 0) Color(0xFFFFF5E1) else Color(0xFFE8A498)).copy(alpha = 0.84f), Offset(px - 7.5f, py - 3.6f), Size(15f, 7.2f))
                }
            }

            val pieceSz = unit * 1.08f
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f - sin(p * PI).toFloat() * 10f), pieceSz)
        }

        GameEndKind.DEFEAT -> {
            // Single fading horizontal silver slash + wind-blown blossoms past a gently tilting King
            val slashFade = (1f - (p / 0.48f).coerceIn(0f, 1f))
            if (slashFade > 0f) {
                drawLine(Color.White.copy(alpha = 0.9f * slashFade), Offset(cx - unit * 1.15f, cy), Offset(cx + unit * 1.15f, cy - unit * 0.12f), 7f * slashFade, StrokeCap.Round)
            }
            val tilt = ((p - 0.10f) / 0.45f).coerceIn(0f, 1f) * 32f
            val pieceSz = unit * 0.98f
            drawPiece(Piece(side.opposite(), PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.46f), pieceSz, rotationDeg = tilt)
            for (i in 0 until 14) {
                val ph = i * 1.43f
                val px = ((ph * 0.31f + p * 0.90f) % 1.2f - 0.1f) * size.width
                val py = cy - unit * 0.6f + (i % 5) * unit * 0.28f + sin(p * 7f + ph) * 18f
                rotate(p * 260f + i * 33f, Offset(px, py)) {
                    drawOval(Color(0xFFE8A498).copy(alpha = 0.82f), Offset(px - 7.5f, py - 3.6f), Size(15f, 7.2f))
                }
            }
        }

        GameEndKind.DRAW -> {
            // Twin crossed steel katana blades with bronze tsuba guards + drifting sakura behind both Kings
            val grow = (p / 0.38f).coerceIn(0f, 1f)
            val half = unit * 0.94f * grow
            // Left-bottom hilt to right-top tip
            drawLine(Color(0xFF232B33).copy(alpha = 0.78f), Offset(cx - half, cy + half * 0.56f), Offset(cx + half, cy - half * 0.56f), 7.5f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.92f), Offset(cx - half * 0.62f, cy + half * 0.35f), Offset(cx + half, cy - half * 0.56f), 3.2f, StrokeCap.Round)
            drawLine(Color(0xFFA22F28).copy(alpha = 0.92f), Offset(cx - half, cy + half * 0.56f), Offset(cx - half * 0.64f, cy + half * 0.36f), 6.2f, StrokeCap.Round)
            // Right-bottom hilt to left-top tip
            drawLine(Color(0xFF232B33).copy(alpha = 0.78f), Offset(cx + half, cy + half * 0.56f), Offset(cx - half, cy - half * 0.56f), 7.5f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.92f), Offset(cx + half * 0.62f, cy + half * 0.35f), Offset(cx - half, cy - half * 0.56f), 3.2f, StrokeCap.Round)
            drawLine(Color(0xFFA22F28).copy(alpha = 0.92f), Offset(cx + half, cy + half * 0.56f), Offset(cx + half * 0.64f, cy + half * 0.36f), 6.2f, StrokeCap.Round)
            // Bronze tsuba handguards
            drawCircle(gold, 7f * grow, Offset(cx - half * 0.62f, cy + half * 0.35f))
            drawCircle(gold, 7f * grow, Offset(cx + half * 0.62f, cy + half * 0.35f))
            for (i in 0 until 12) {
                val ph = i * 1.7f
                val px = ((ph * 0.33f + p * 0.55f) % 1.15f - 0.08f) * size.width
                val py = cy - unit * 0.55f + (i % 4) * unit * 0.32f + sin(p * 6f + ph) * 14f
                rotate(p * 200f + i * 38f, Offset(px, py)) {
                    drawOval(Color(0xFFE8A498).copy(alpha = 0.72f), Offset(px - 6.5f, py - 3.2f), Size(13f, 6.4f))
                }
            }
            drawBalancedPair(cx, cy, unit, PieceType.KING, set)
        }
    }
}

// -----------------------------------------------------------------------------
// Shared Geometry Helpers
// -----------------------------------------------------------------------------

private fun DrawScope.drawBalancedPair(cx: Float, cy: Float, unit: Float, pieceType: PieceType, set: ChessSetSpec) {
    val sz = unit * 0.84f
    drawPiece(Piece(Side.WHITE, pieceType), set, Offset(cx - sz * 1.02f, cy - sz * 0.46f), sz)
    drawPiece(Piece(Side.BLACK, pieceType), set, Offset(cx + sz * 0.02f, cy - sz * 0.46f), sz)
}

private fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color, fill: Boolean = true) {
    if (radius <= 0.5f) return
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    if (fill) drawPath(path, color, style = Fill) else drawPath(path, color, style = Stroke(3.0f))
}

private fun DrawScope.drawStar8(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else radius * 0.42f
        val a = i * (PI / 4.0)
        val x = center.x + (cos(a) * r).toFloat()
        val y = center.y + (sin(a) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, style = Fill)
}

private fun DrawScope.drawOctagon(center: Offset, radius: Float, angleDeg: Float, color: Color, strokeWidth: Float) {
    if (radius <= 1f) return
    val path = Path()
    val rot = angleDeg * (PI / 180.0)
    for (i in 0 until 8) {
        val a = rot + i * (PI / 4.0)
        val x = center.x + (cos(a) * radius).toFloat()
        val y = center.y + (sin(a) * radius).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color, style = Stroke(strokeWidth))
}

private fun DrawScope.drawCloudPuff(center: Offset, r: Float, color: Color) {
    drawCircle(color, r * 0.76f, Offset(center.x - r * 0.58f, center.y + r * 0.14f))
    drawCircle(color, r, Offset(center.x, center.y - r * 0.08f))
    drawCircle(color, r * 0.72f, Offset(center.x + r * 0.62f, center.y + r * 0.16f))
}
