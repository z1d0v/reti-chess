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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.reti.app.ui.board.RoninFighterPose
import com.reti.app.ui.board.RoninFighterRenderer.CRIMSON_SILK
import com.reti.app.ui.board.RoninFighterRenderer.GOLD_IMPERIAL
import com.reti.app.ui.board.RoninFighterRenderer.GOLD_LIGHT
import com.reti.app.ui.board.RoninFighterRenderer.INK_SUMI
import com.reti.app.ui.board.RoninFighterRenderer.JADE_SILK
import com.reti.app.ui.board.RoninFighterRenderer.STEEL_BRIGHT
import com.reti.app.ui.board.RoninFighterRenderer.drawBallisticSparks
import com.reti.app.ui.board.RoninFighterRenderer.drawCurvedBladeRibbon
import com.reti.app.ui.board.RoninFighterRenderer.drawDriftingPetals
import com.reti.app.ui.board.RoninFighterRenderer.drawImpactBurst
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaSpeedLines
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaArchetype
import com.reti.app.ui.board.RoninFighterRenderer.drawSteelGlint
import com.reti.app.ui.board.RoninFighterRenderer.drawSumiGoldenDragon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Theme-specific end-of-game & extended cinematic **Checkmate** overlay sweeping over the finished board.
 *
 * - **Checkmate (~4.2 s):** Extended dramatic cinema climax with sliding widescreen letterbox bars,
 *   two-King showdown choreography, and (in **Ronin**) a full manga *Shōbu Ari (勝負あり)* Shogun
 *   Golden-Dragon impact-frame finale.
 * - **Timeout / Draw (~2.8 s):** Poised, translucent table-voiced resolution.
 */
@Composable
fun GameEndOverlay(
    anim: GameEndAnimation,
    onDismiss: () -> Unit,
) {
    val set = remember(anim.setId) { ChessSets.of(anim.setId) }
    val type = RetiType.current
    val textMeasurer = rememberTextMeasurer()
    val progress = remember(anim.nonce) { Animatable(0f) }
    val durationMs = when {
        anim.setId == ChessSetId.WASHI && anim.isCheckmate -> 4800
        anim.setId == ChessSetId.WASHI -> 3300
        anim.isCheckmate -> 4200
        else -> 2800
    }

    LaunchedEffect(anim.nonce) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        onDismiss()
    }

    val p = progress.value
    val envelope = when {
        p < 0.08f -> (p / 0.08f).coerceIn(0f, 1f)
        p > 0.87f -> ((1f - p) / 0.13f).coerceIn(0f, 1f)
        else -> 1f
    }
    // On dramatic Checkmates, reveal the title banner right after the decisive impact beat!
    val bannerStart = if (anim.isCheckmate) 0.42f else 0.18f
    val bannerAlpha = ((p - bannerStart) / 0.14f).coerceIn(0f, 1f) * envelope
    val bannerLift = (1f - ((p - bannerStart) / 0.18f).coerceIn(0f, 1f)) * 34f
    val displaySide = anim.winnerSide ?: Side.WHITE

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(envelope)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        set.bg.copy(alpha = if (anim.isCheckmate) 0.84f else 0.72f),
                        set.bg.copy(alpha = if (anim.isCheckmate) 0.56f else 0.42f),
                    ),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (p >= 0.12f) onDismiss() },
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (set.id) {
                ChessSetId.MODERN -> drawModernEnd(p, anim.kind, displaySide, set, anim.isCheckmate)
                ChessSetId.WASHI -> drawWashiEnd(p, anim.kind, displaySide, set, anim.isCheckmate)
                ChessSetId.WALNUT -> drawWalnutEnd(p, anim.kind, displaySide, set, anim.isCheckmate)
                ChessSetId.RONIN -> drawRoninEnd(p, anim.kind, displaySide, set, anim.isCheckmate, textMeasurer)
                ChessSetId.FABLE -> drawFableEnd(p, anim.kind, displaySide, set, anim.isCheckmate)
            }
            // Dramatic cinema letterbox bars framing Checkmate climaxes!
            if (anim.isCheckmate) {
                val barSlide = when {
                    p < 0.14f -> (p / 0.14f).let { u -> 1f - (1f - u) * (1f - u) }
                    p > 0.88f -> ((1f - p) / 0.12f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val barH = size.height * 0.088f * barSlide
                drawRect(Color(0xFF0A0C0B), Offset.Zero, Size(size.width, barH))
                drawRect(Color(0xFF0A0C0B), Offset(0f, size.height - barH), Size(size.width, barH))
                drawLine(set.accent.copy(alpha = 0.55f * barSlide), Offset(0f, barH), Offset(size.width, barH), 2.2f)
                drawLine(set.accent.copy(alpha = 0.55f * barSlide), Offset(0f, size.height - barH), Offset(size.width, size.height - barH), 2.2f)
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

private fun DrawScope.drawModernEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec, isCheckmate: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f
    val ease = 1f - (1f - (p / 0.45f).coerceIn(0f, 1f)) * (1f - (p / 0.45f).coerceIn(0f, 1f))

    when (kind) {
        GameEndKind.VICTORY -> {
            // Dramatic Checkmate architectural eclipse shockwave + counter-rotating astrolabe!
            val flash = (1f - (p / (if (isCheckmate) 0.34f else 0.24f)).coerceIn(0f, 1f))
            if (flash > 0f) {
                drawCircle(set.accentBright.copy(alpha = (if (isCheckmate) 0.34f else 0.22f) * flash), unit * (0.4f + (1f - flash) * 1.45f), Offset(cx, cy))
            }
            for (i in 0 until (if (isCheckmate) 28 else 20)) {
                val a = (i / (if (isCheckmate) 28f else 20f)) * 2f * PI.toFloat() + p * 0.48f
                val r0 = unit * 0.38f
                val r1 = unit * (0.90f + 0.62f * ease)
                drawLine(
                    color = set.accent.copy(alpha = (0.20f + 0.18f * (i % 2)) * ease),
                    start = Offset(cx + cos(a) * r0, cy + sin(a) * r0),
                    end = Offset(cx + cos(a) * r1, cy + sin(a) * r1),
                    strokeWidth = if (i % 2 == 0) 2.6f else 1.2f,
                    cap = StrokeCap.Round,
                )
            }
            drawOctagon(Offset(cx, cy), unit * 0.84f * ease, p * 22f, set.accent.copy(alpha = 0.54f * ease), strokeWidth = 2.0f)
            if (isCheckmate) {
                drawOctagon(Offset(cx, cy), unit * 1.08f * ease, -p * 16f, set.accentBright.copy(alpha = 0.36f * ease), strokeWidth = 1.4f)
            }
            drawCircle(set.accent.copy(alpha = 0.78f * ease), unit * 0.72f * ease, Offset(cx, cy), style = Stroke(3.0f))
            drawCircle(set.accentBright.copy(alpha = 0.40f * ease), unit * 0.96f * ease, Offset(cx, cy), style = Stroke(1.5f))
            for (i in 0 until (if (isCheckmate) 18 else 12)) {
                val a = i * 0.42f + p * 1.5f
                val d = unit * (0.48f + 0.68f * p)
                val sx = cx + cos(a) * d
                val sy = cy + sin(a) * d
                drawDiamond(Offset(sx, sy), 6.5f * (1f - p * 0.35f), set.accentBright.copy(alpha = 0.88f * (1f - p * 0.35f)))
            }
            // On Checkmate: toppled enemy King falls softly in shadow beside the ascending victor!
            if (isCheckmate) {
                val fall = ((p - 0.12f) / 0.36f).coerceIn(0f, 1f)
                val fallenSz = unit * 0.76f
                drawPiece(
                    Piece(side.opposite(), PieceType.KING),
                    set,
                    Offset(cx + unit * (0.30f + 0.18f * fall) - fallenSz * 0.5f, cy + unit * 0.24f - fallenSz * 0.5f),
                    fallenSz,
                    alpha = 0.52f * (1f - p * 0.25f),
                    rotationDeg = 86f * fall,
                )
            }
            val pieceSz = unit * (if (isCheckmate) 1.12f else 1.04f)
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f - (if (isCheckmate) unit * 0.12f else 0f), cy - pieceSz * 0.5f - sin(p * PI).toFloat() * 16f), pieceSz)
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

private fun DrawScope.drawWashiEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec, isCheckmate: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f

    when (kind) {
        GameEndKind.VICTORY -> {
            val rawSweep = ((p - 0.04f) / (if (isCheckmate) 0.44f else 0.48f)).coerceIn(0f, 1f)
            val smoothSweep = 1f - (1f - rawSweep) * (1f - rawSweep) * (1f - rawSweep)
            val sweep = smoothSweep * 340f
            val r = unit * (if (isCheckmate) 0.90f else 0.84f)
            // Slow-motion kare-sansui Zen ripples expanding silently behind the ensō
            for (ring in 0..1) {
                val rt = ((p - ring * 0.16f) / 0.84f).coerceIn(0f, 1f)
                if (rt > 0f) {
                    val re = 1f - (1f - rt) * (1f - rt) * (1f - rt)
                    drawCircle(
                        color = Color(0xFF9C7638).copy(alpha = 0.24f * (1f - rt)),
                        radius = r * (0.65f + 0.85f * re),
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.0f),
                    )
                }
            }
            drawArc(Color(0xFF24211E).copy(alpha = 0.88f), -108f, sweep, false, Offset(cx - r, cy - r), Size(r * 2f, r * 2f), style = Stroke(if (isCheckmate) 16f else 13f, cap = StrokeCap.Round))
            drawArc(Color(0xFF24211E).copy(alpha = 0.28f), -102f, sweep * 0.9f, false, Offset(cx - r + 5f, cy - r + 5f), Size((r - 5f) * 2f, (r - 5f) * 2f), style = Stroke(5.5f, cap = StrokeCap.Round))

            // Slow-motion drifting antique gold leaf flecks
            for (i in 0 until (if (isCheckmate) 28 else 18)) {
                val fx = cx + cos(i * 1.9f + p * 0.95f) * unit * (0.45f + (i % 4) * 0.24f)
                val fy = cy + sin(i * 2.1f - p * 0.82f) * unit * (0.35f + (i % 3) * 0.26f)
                rotate(p * 85f + i * 35f, Offset(fx, fy)) {
                    drawRect(Color(0xFFC29B59).copy(alpha = 0.74f), Offset(fx - 4.5f, fy - 4.5f), Size(9f, 9f))
                }
            }
            if (isCheckmate) {
                val bow = ((p - 0.16f) / 0.34f).coerceIn(0f, 1f)
                val fallenSz = unit * 0.74f
                drawPiece(Piece(side.opposite(), PieceType.KING), set, Offset(cx + unit * 0.42f - fallenSz * 0.5f, cy + unit * 0.20f - fallenSz * 0.5f), fallenSz, alpha = 0.52f, rotationDeg = 76f * bow)
            }
            val pieceSz = unit * (if (isCheckmate) 1.08f else 1.02f)
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f - (if (isCheckmate) unit * 0.10f else 0f), cy - pieceSz * 0.5f), pieceSz)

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

private fun DrawScope.drawWalnutEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec, isCheckmate: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f
    val ease = (p / 0.40f).coerceIn(0f, 1f)

    when (kind) {
        GameEndKind.VICTORY -> {
            drawCircle(
                Brush.radialGradient(listOf(set.accent.copy(alpha = (if (isCheckmate) 0.44f else 0.34f) * ease), Color.Transparent), Offset(cx, cy), unit * 1.55f),
                unit * 1.55f,
                Offset(cx, cy),
            )
            for (i in 0 until (if (isCheckmate) 40 else 28)) {
                val drift = (p * 1.35f + i * 0.11f) % 1f
                val ex = cx + sin(i * 2.5f + p * 3.4f) * unit * 1.25f
                val ey = cy + unit * 0.92f - drift * unit * 2.1f
                val a = sin(drift * PI).toFloat().coerceIn(0f, 1f) * 0.82f
                drawCircle(Color(0xFFF3C677).copy(alpha = a), 2.5f + (i % 3) * 1.5f, Offset(ex, ey))
            }
            drawCircle(set.accent.copy(alpha = 0.82f * ease), unit * 0.82f * ease, Offset(cx, cy), style = Stroke(3.4f))
            drawCircle(set.accentBright.copy(alpha = 0.46f * ease), unit * 0.94f * ease, Offset(cx, cy), style = Stroke(1.8f))
            for (k in 0 until 4) {
                val ka = k * (PI.toFloat() * 0.5f)
                drawDiamond(Offset(cx + cos(ka) * unit * 0.88f * ease, cy + sin(ka) * unit * 0.88f * ease), 6f * ease, set.accentBright.copy(alpha = 0.92f))
            }
            // Classic OTB Staunton Checkmate: enemy King dramatically tips onto the parlor walnut!
            if (isCheckmate) {
                val tableY = cy + unit * 0.48f
                drawLine(set.accentHairline, Offset(cx - unit * 1.2f, tableY), Offset(cx + unit * 1.2f, tableY), 3f)
                val roll = ((p - 0.12f) / 0.36f).coerceIn(0f, 1f)
                val fallenSz = unit * 0.78f
                drawPiece(
                    Piece(side.opposite(), PieceType.KING),
                    set,
                    Offset(cx + unit * (0.28f + 0.22f * roll) - fallenSz * 0.5f, tableY - fallenSz * 0.82f),
                    fallenSz,
                    alpha = 0.78f,
                    rotationDeg = 88f * roll,
                )
                if (roll > 0.72f) {
                    val puff = ((roll - 0.72f) / 0.28f).coerceIn(0f, 1f)
                    drawCircle(Color(0xFFE6C896).copy(alpha = 0.32f * (1f - puff)), 12f + puff * 28f, Offset(cx + unit * 0.62f, tableY - 6f - puff * 10f))
                }
            }
            val pieceSz = unit * (if (isCheckmate) 1.10f else 1.06f)
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f - (if (isCheckmate) unit * 0.14f else 0f), cy - pieceSz * 0.5f), pieceSz)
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

private fun DrawScope.drawFableEnd(p: Float, kind: GameEndKind, side: Side, set: ChessSetSpec, isCheckmate: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f

    when (kind) {
        GameEndKind.VICTORY -> {
            val cols = listOf(Color(0xFFE59B38), Color(0xFF83B27A), Color(0xFFE05A52), Color(0xFFF3C969), Color(0xFF5D8BD4))
            if (isCheckmate) {
                // Grand storybook checkmate rainbow fanfare arch!
                val sweep = ((p / 0.34f).coerceIn(0f, 1f)) * 180f
                for ((idx, col) in cols.take(4).withIndex()) {
                    val r = unit * (1.24f - idx * 0.08f)
                    drawArc(col.copy(alpha = 0.55f), 180f, sweep, false, Offset(cx - r, cy - r + unit * 0.25f), Size(r * 2f, r * 2f), style = Stroke(8f, cap = StrokeCap.Round))
                }
            }
            for (i in 0 until (if (isCheckmate) 44 else 30)) {
                val a = i * 2.39996f
                val d = unit * (0.34f + (i % 5) * 0.26f) * (p * 1.7f).coerceAtMost(1.18f)
                val sx = cx + cos(a + p * 1.0f) * d
                val sy = cy + sin(a + p * 1.0f) * d + p * p * unit * 0.32f
                drawStar8(Offset(sx, sy), 7.5f + (i % 3) * 3.2f, cols[i % cols.size].copy(alpha = 0.92f))
            }
            if (isCheckmate) {
                // Defeated King tumbling playfully off to the right with dizzy stars!
                val tum = ((p - 0.10f) / 0.45f).coerceIn(0f, 1f)
                if (tum < 0.95f) {
                    val fSz = unit * 0.80f
                    drawPiece(Piece(side.opposite(), PieceType.KING), set, Offset(cx + unit * (0.32f + 0.55f * tum) - fSz * 0.5f, cy - sin(tum * PI).toFloat() * unit * 0.38f - fSz * 0.4f), fSz, alpha = (1f - tum).coerceIn(0f, 1f), rotationDeg = 180f * tum, fableExpression = FableExpression.DAZED)
                }
            }
            val hop = abs(sin(p * PI * (if (isCheckmate) 5.0 else 4.0))).toFloat() * unit * 0.28f
            val pieceSz = unit * (if (isCheckmate) 1.12f else 1.06f)
            drawPiece(Piece(side, PieceType.KING), set, Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.45f - hop), pieceSz, rotationDeg = sin(p * PI * 4.0).toFloat() * 8f, fableExpression = FableExpression.NORMAL)
            // Cheerful bouncing storybook crown glint overhead
            drawStar8(Offset(cx, cy - pieceSz * 0.62f - hop * 1.18f), 15f, Color(0xFFF3C969).copy(alpha = 0.96f))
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
// 5. RONIN — Full Manga Checkmate Climax (勝負あり!) / Katana Cross-Slash / Crossed Blades
// =============================================================================

private fun DrawScope.drawRoninEnd(
    p: Float,
    kind: GameEndKind,
    side: Side,
    set: ChessSetSpec,
    isCheckmate: Boolean,
    textMeasurer: TextMeasurer,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.43f
    val unit = minOf(size.width, size.height) * 0.30f
    val gold = GOLD_IMPERIAL

    // FULL DRAMATIC MANGA CHECKMATE CLIMAX (4.2 seconds!)
    if (isCheckmate && kind != GameEndKind.DRAW) {
        drawRoninCheckmateClimax(p, kind, side, textMeasurer)
        return
    }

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

/**
 * Full-screen 4.2-second **Manga Checkmate Climax (勝負あり!)** for **Ronin**:
 * - Act 1 (`0.00..0.34`): Rising crimson sun + roaring **Golden Sumi-e Ink Dragon** surging across
 *   the dojo behind the victorious Shogun as radial speed lines converge!
 * - Act 2 (`0.34..0.41`): **Stark B&W Manga Impact Frame (黒白反転)** — bone-white flash, solid black
 *   Shogun silhouettes, 64 explosive radial focus lines, and colossal crimson cross-slash!
 * - Act 3 (`0.41..1.00`): Defeated Shogun takes a dignified knee planting the great *Odachi* upright
 *   as 54 cherry-blossom petals storm across the giant crimson moon & vermilion **勝負** seal slams!
 */
private fun DrawScope.drawRoninCheckmateClimax(
    p: Float,
    kind: GameEndKind,
    winnerSide: Side,
    textMeasurer: TextMeasurer,
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val groundY = h * 0.58f
    val fighterH = minOf(w, h) * 0.44f
    val isVictory = kind == GameEndKind.VICTORY

    val winCloth = if (winnerSide == Side.WHITE) Color(0xFFF7F1E2) else Color(0xFF1F2631)
    val winShade = if (winnerSide == Side.WHITE) Color(0xFFD9CDBA) else Color(0xFF12171E)
    val winSash = if (winnerSide == Side.WHITE) CRIMSON_SILK else JADE_SILK
    val loseCloth = if (winnerSide == Side.WHITE) Color(0xFF1F2631) else Color(0xFFF7F1E2)
    val loseShade = if (winnerSide == Side.WHITE) Color(0xFF12171E) else Color(0xFFD9CDBA)
    val loseSash = if (winnerSide == Side.WHITE) JADE_SILK else CRIMSON_SILK

    // ACT 2: STARK B&W MANGA IMPACT INVERSION FRAME (p = 0.34 .. 0.41)!
    if (p in 0.34f..0.41f) {
        val u = (p - 0.34f) / 0.07f
        drawRect(Color(0xFFFFFDF7), Offset.Zero, Size(w, h))
        drawMangaSpeedLines(Offset(cx, groundY - fighterH * 0.48f), 0f, 0f, w, h, 64, fighterH * 0.32f, INK_SUMI, 0.95f, seed = 1921)
        drawMangaArchetype(
            RoninFighterPose(Offset(cx + w * 0.16f, groundY), -1f, -0.42f, 0.54f, -1.6f, 1.2f, -2.0f, cloakBillow = 1.6f, silhouetteOnly = true),
            PieceType.KING, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, fighterH, 1f,
        )
        drawMangaArchetype(
            RoninFighterPose(Offset(cx - w * 0.08f, groundY), 1f, 0.46f, 0.44f, 0.72f, 1.3f, 0.55f, cloakBillow = 1.8f, silhouetteOnly = true),
            PieceType.KING, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, fighterH, 1f,
        )
        // Colossal crimson & black cross-screen decisive cleave!
        val sy = groundY - fighterH * 0.50f
        drawLine(INK_SUMI, Offset(0f, sy + fighterH * 0.46f), Offset(w, sy - fighterH * 0.46f), strokeWidth = fighterH * (0.28f - 0.06f * u), cap = StrokeCap.Round)
        drawLine(CRIMSON_SILK, Offset(0f, sy + fighterH * 0.46f), Offset(w, sy - fighterH * 0.46f), strokeWidth = fighterH * 0.16f, cap = StrokeCap.Round)
        drawLine(Color.White, Offset(0f, sy + fighterH * 0.46f), Offset(w, sy - fighterH * 0.46f), strokeWidth = fighterH * 0.065f, cap = StrokeCap.Round)
        return
    }

    // Camera shake immediately following the Impact Frame!
    val shake = if (p in 0.41f..0.56f) {
        val su = (p - 0.41f) / 0.15f
        val mag = w * 0.020f * (1f - su)
        Offset(sin(p * 320f) * mag, cos(p * 270f) * mag * 0.7f)
    } else {
        Offset.Zero
    }

    // Giant rising imperial crimson moon + atmospheric eclipse glow!
    val moonGrowth = (p / 0.34f).coerceIn(0f, 1f)
    val moonR = minOf(w, h) * (0.26f + 0.08f * moonGrowth)
    val moonC = Offset(cx + shake.x, groundY - fighterH * 0.58f + shake.y)
    drawCircle(
        Brush.radialGradient(
            listOf(
                (if (isVictory) CRIMSON_SILK else Color(0xFF424B54)).copy(alpha = 0.42f * moonGrowth),
                (if (isVictory) GOLD_IMPERIAL else Color(0xFF1F272E)).copy(alpha = 0.16f * moonGrowth),
                Color.Transparent,
            ),
            center = moonC,
            radius = moonR * 1.95f,
        ),
        moonR * 1.95f,
        moonC,
    )
    drawCircle((if (isVictory) CRIMSON_SILK else Color(0xFF564B48)).copy(alpha = 0.28f * moonGrowth), moonR, moonC)
    drawCircle(GOLD_IMPERIAL.copy(alpha = 0.52f * moonGrowth), moonR * 1.06f, moonC, style = Stroke(3.2f))

    // Calligraphic courtyard horizon & ground contact shadows
    drawLine(INK_SUMI.copy(alpha = 0.75f), Offset(0f, groundY + shake.y), Offset(w, groundY + shake.y), 3.6f)

    if (p < 0.34f) {
        // ACT 1: Shogun Golden-Dragon Draw & Charging Showdown!
        val u = (p / 0.34f).coerceIn(0f, 1f)
        val ease = 1f - (1f - u) * (1f - u)
        drawMangaSpeedLines(moonC, 0f, 0f, w, h, 44, fighterH * 0.48f, INK_SUMI, 0.28f * u, seed = 404)

        val atkX = cx - w * (0.34f - 0.24f * ease)
        val defX = cx + w * (0.28f - 0.06f * ease)
        drawOval(INK_SUMI.copy(alpha = 0.24f), Offset(atkX - fighterH * 0.30f, groundY - 12f), Size(fighterH * 0.60f, 24f))
        drawOval(INK_SUMI.copy(alpha = 0.22f), Offset(defX - fighterH * 0.30f, groundY - 12f), Size(fighterH * 0.60f, 24f))

        // Roaring Golden Ink Dragon coiling behind the charging Shogun!
        if (u > 0.25f) {
            val du = (u - 0.25f) / 0.75f
            drawSumiGoldenDragon(
                start = Offset(atkX - fighterH * 0.42f, groundY - fighterH * 0.48f),
                end = Offset(atkX + fighterH * (0.20f + 0.85f * du), groundY - fighterH * 0.56f),
                amplitude = fighterH * 0.22f,
                accent = GOLD_IMPERIAL,
                alpha = du * 0.90f,
                phase = u * 6f,
            )
        }
        drawMangaArchetype(
            RoninFighterPose(Offset(defX, groundY), -1f, 0.08f, 0.28f, -1.25f, 0.65f, -1.58f, cloakBillow = 1.3f, sashPhase = u * 8f, expressionIntensity = 0.85f),
            PieceType.KING, loseCloth, loseShade, GOLD_IMPERIAL, loseSash, fighterH, 1f,
        )
        drawMangaArchetype(
            RoninFighterPose(Offset(atkX, groundY), 1f, 0.36f * ease, 0.36f, -2.1f + 2.4f * ease, 1.15f, -2.65f + 2.75f * ease, cloakBillow = 1.6f, sashPhase = u * 10f, expressionIntensity = 1f),
            PieceType.KING, winCloth, winShade, GOLD_IMPERIAL, winSash, fighterH, 1f,
        )
        if (u > 0.55f) {
            val g = sin(((u - 0.55f) / 0.45f) * PI).toFloat()
            drawSteelGlint(Offset(cx, groundY - fighterH * 0.54f), fighterH * 0.48f * g, g, GOLD_LIGHT)
        }
    } else {
        // ACT 3: AFTERMATH — Fallen Shogun Kneeling Beside Upright Odachi & 54-Petal Sakura Storm!
        val u = ((p - 0.41f) / 0.59f).coerceIn(0f, 1f)
        val postBlast = (u / 0.35f).coerceIn(0f, 1f)
        val fadeBlast = (1f - postBlast).coerceIn(0f, 1f)
        val kneel = (u / 0.30f).coerceIn(0f, 1f)

        val atkX = cx - w * 0.16f + shake.x
        val defX = cx + w * (0.20f + 0.04f * kneel) + shake.x
        drawOval(INK_SUMI.copy(alpha = 0.24f), Offset(atkX - fighterH * 0.30f, groundY + shake.y - 12f), Size(fighterH * 0.60f, 24f))
        drawOval(INK_SUMI.copy(alpha = 0.22f), Offset(defX - fighterH * 0.30f, groundY + shake.y - 12f), Size(fighterH * 0.60f, 24f))

        // Lingering Golden Dragon & twin diagonal cross-slash fading majestically!
        if (fadeBlast > 0.02f) {
            drawSumiGoldenDragon(
                Offset(atkX - fighterH * 0.30f, groundY - fighterH * 0.46f),
                Offset(w * 0.92f, groundY - fighterH * 0.58f),
                amplitude = fighterH * 0.26f,
                accent = GOLD_IMPERIAL,
                alpha = fadeBlast * 0.92f,
                phase = 6f + u * 8f,
            )
            drawCurvedBladeRibbon(moonC, fighterH * 0.95f, -2.55f, 3.85f, CRIMSON_SILK, STEEL_BRIGHT, fadeBlast * 0.90f, fighterH * 0.14f)
            drawImpactBurst(Offset(defX, groundY - fighterH * 0.50f), postBlast, GOLD_IMPERIAL, fighterH * 1.15f)
            drawBallisticSparks(Offset(defX, groundY - fighterH * 0.50f), postBlast, 56, fighterH * 1.20f, seed = 2026, accentTint = GOLD_IMPERIAL)
        }

        // Defeated Shogun drops onto one dignified knee planting the colossal Odachi blade upright!
        drawMangaArchetype(
            RoninFighterPose(
                Offset(defX, groundY + shake.y), -1f,
                torsoLean = 0.22f * kneel, crouch = 0.42f + 0.46f * kneel,
                frontArmAngle = 0.72f, backArmAngle = 1.0f, weaponAngle = 1.55f,
                cloakBillow = 1.35f, sashPhase = 10f + u * 6f, expressionIntensity = 0.2f,
            ),
            PieceType.KING, loseCloth, loseShade, GOLD_IMPERIAL, loseSash, fighterH, 0.92f,
        )

        // Victorious Shogun stands poised & composed with blade lowered against the giant moon!
        drawMangaArchetype(
            RoninFighterPose(
                Offset(atkX, groundY + shake.y), 1f,
                torsoLean = 0.08f, crouch = 0.18f,
                frontArmAngle = 0.48f, backArmAngle = 1.1f, weaponAngle = 0.78f,
                cloakBillow = 1.55f, sashPhase = 10f + u * 8f, expressionIntensity = 0.90f,
            ),
            PieceType.KING, winCloth, winShade, GOLD_IMPERIAL, winSash, fighterH, 1f,
        )

        // Sweeping 54-petal cherry-blossom tempest across the entire screen!
        drawDriftingPetals(Offset(cx - w * 0.25f, groundY - fighterH * 0.55f), u * 0.9f, 1f, 30, fighterH * 1.65f)
        drawDriftingPetals(Offset(cx + w * 0.10f, groundY - fighterH * 0.25f), (u * 0.85f + 0.15f).coerceAtMost(1f), 1f, 24, fighterH * 1.45f)

        // Bold vermilion calligraphy hanko seal ("勝負" — Match Decided!) slamming cleanly!
        val sealT = ((p - 0.48f) / 0.12f).coerceIn(0f, 1f)
        if (sealT > 0f) {
            val sc = 1.65f - 0.65f * sealT
            val sz = fighterH * 0.34f * sc
            val sx = cx + fighterH * 0.64f - sz * 0.5f
            val sy = moonC.y - fighterH * 0.52f - sz * 0.5f
            drawRoundRect(CRIMSON_SILK.copy(alpha = 0.95f * sealT), Offset(sx, sy), Size(sz, sz), CornerRadius(8f, 8f))
            drawRoundRect(Color(0xFFFFF7E8).copy(alpha = 0.90f * sealT), Offset(sx + 5f, sy + 5f), Size(sz - 10f, sz - 10f), CornerRadius(5f, 5f), style = Stroke(2.4f))
            val stampText = textMeasurer.measure(
                "勝負",
                style = TextStyle(
                    color = Color(0xFFFFF7E8).copy(alpha = 0.96f * sealT),
                    fontSize = (sz * 0.34f / density).coerceIn(12f, 26f).sp,
                    fontWeight = FontWeight.Black,
                ),
            )
            drawText(stampText, topLeft = Offset(sx + (sz - stampText.size.width) * 0.5f, sy + (sz - stampText.size.height) * 0.5f))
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
