package com.reti.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.StrokeJoin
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
import com.reti.app.ui.AscentCeremony
import com.reti.app.ui.AscentCeremonyTier
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen 4.4-second retro-console-inspired **Ascent** Finale ceremony.
 *
 * Plays bespoke theme-specific kinetic visuals for all five tables across three endings:
 * - [AscentCeremonyTier.NEW_RECORD] (New Personal Best — Champagne Gold)
 * - [AscentCeremonyTier.MILESTONE] (Strong Climb — Silver / Bronze)
 * - [AscentCeremonyTier.EARLY_FALL] (Rung 1 Fall — playful comedic theme-matched consolation)
 */
@Composable
fun AscentCeremonyOverlay(
    ceremony: AscentCeremony,
    onDismiss: () -> Unit,
) {
    val set = remember(ceremony.setId) { ChessSets.of(ceremony.setId) }
    val type = RetiType.current
    val progress = remember(ceremony.nonce) { Animatable(0f) }

    LaunchedEffect(ceremony.nonce) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 4400, easing = LinearEasing),
        )
        onDismiss()
    }

    val p = progress.value
    val envelope = when {
        p < 0.09f -> (p / 0.09f).coerceIn(0f, 1f)
        p > 0.89f -> ((1f - p) / 0.11f).coerceIn(0f, 1f)
        else -> 1f
    }
    val cardAlpha = ((p - 0.34f) / 0.18f).coerceIn(0f, 1f) * envelope
    val cardSlideY = (1f - ((p - 0.34f) / 0.22f).coerceIn(0f, 1f)) * 42f

    val medalColor = when (ceremony.tier) {
        AscentCeremonyTier.NEW_RECORD -> Color(0xFFD9AE54)
        AscentCeremonyTier.MILESTONE -> Color(0xFFBFC8D4)
        AscentCeremonyTier.EARLY_FALL -> set.muted
    }
    val headline = when (ceremony.tier) {
        AscentCeremonyTier.NEW_RECORD -> "New Record · ${ceremony.runElo}"
        AscentCeremonyTier.MILESTONE -> "Ascent · ${ceremony.runElo}"
        AscentCeremonyTier.EARLY_FALL -> earlyFallTitle(set.id)
    }
    val flavorLine = ceremonyFlavorLine(set.id, ceremony.tier)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(envelope)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        set.bg.copy(alpha = 0.94f),
                        set.surface.copy(alpha = 0.97f),
                        set.bg.copy(alpha = 0.96f),
                    ),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (p >= 0.12f) onDismiss() },
            ),
    ) {
        // FULL-SCREEN THEME-BESPOKE KINETIC CANVAS
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (set.id) {
                ChessSetId.MODERN -> drawModernCeremony(p, ceremony.tier, set, medalColor)
                ChessSetId.WASHI -> drawWashiCeremony(p, ceremony.tier, set, medalColor)
                ChessSetId.WALNUT -> drawWalnutCeremony(p, ceremony.tier, set, medalColor)
                ChessSetId.RONIN -> drawRoninCeremony(p, ceremony.tier, set, medalColor)
                ChessSetId.FABLE -> drawFableCeremony(p, ceremony.tier, set, medalColor)
            }
        }

        // CRISP ELO REVEAL CARD (lower third, leaving centerpiece unobstructed)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 54.dp)
                .graphicsLayer {
                    alpha = cardAlpha
                    translationY = cardSlideY
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(set.surfaceElev.copy(alpha = 0.94f))
                    .border(
                        width = if (ceremony.tier == AscentCeremonyTier.NEW_RECORD) 1.5.dp else 1.dp,
                        color = if (ceremony.tier == AscentCeremonyTier.EARLY_FALL) set.hairline else medalColor.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(16.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${set.id.displayName.uppercase()} · ${ceremony.rank.label.uppercase()}",
                    style = type.monoAccent.copy(color = if (ceremony.tier == AscentCeremonyTier.EARLY_FALL) set.muted else medalColor),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = headline,
                    style = type.sheetTitle.copy(color = if (ceremony.tier == AscentCeremonyTier.EARLY_FALL) set.ink else medalColor),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (ceremony.accuracyPercent > 0) "Played like ~${ceremony.playQualityElo} · ${ceremony.accuracyPercent}% accuracy" else "Run rating · ${ceremony.runElo} Elo",
                    style = type.rowTitle,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = flavorLine,
                    style = type.body,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(text = ceremony.summaryLabel, style = type.monoAccent)
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Tap anywhere to continue",
                style = type.mono,
                modifier = Modifier.alpha(((p - 0.30f) / 0.15f).coerceIn(0f, 0.72f)),
            )
        }
    }
}

private fun earlyFallTitle(setId: ChessSetId): String = when (setId) {
    ChessSetId.RONIN -> "Back to the Dojo"
    ChessSetId.WASHI -> "Humble Apprentice"
    ChessSetId.FABLE -> "Dizzy Tumble!"
    ChessSetId.WALNUT -> "Toppled Pawn"
    ChessSetId.MODERN -> "First Step, Pure Zen"
}

private fun ceremonyFlavorLine(setId: ChessSetId, tier: AscentCeremonyTier): String = when (tier) {
    AscentCeremonyTier.NEW_RECORD -> when (setId) {
        ChessSetId.RONIN -> "The blade is sheathed under falling blossoms — a new personal peak across the courtyard."
        ChessSetId.WASHI -> "A single unbroken sumi stroke marks a new summit."
        ChessSetId.FABLE -> "The whole wooden kingdom is cheering your brand-new record!"
        ChessSetId.WALNUT -> "Timeless precision — a new high mark across satin maple and roasted walnut."
        ChessSetId.MODERN -> "Clarity, calculation, and quiet geometry — a new personal best."
    }
    AscentCeremonyTier.MILESTONE -> "A sharp, composed climb — ready to push one rung higher next time."
    AscentCeremonyTier.EARLY_FALL -> when (setId) {
        ChessSetId.RONIN -> "Your katana slipped right out of the scabbard — every master starts with a tumble."
        ChessSetId.WASHI -> "One autumn leaf falls quietly. Tomorrow's board begins fresh."
        ChessSetId.FABLE -> "A few dizzy stars and a wobbly crown — ready for an instant rematch!"
        ChessSetId.WALNUT -> "Even a grandmaster knocks over a pawn once in a while."
        ChessSetId.MODERN -> "Minimal steps, maximum humility. Try another climb."
    }
}

// =============================================================================
// 1. MODERN — OLED Champagne-Gold Orbital Constellation vs. Tumbling Minimal Pawn
// =============================================================================

private fun DrawScope.drawModernCeremony(
    p: Float,
    tier: AscentCeremonyTier,
    set: ChessSetSpec,
    medal: Color,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.36f
    val unit = minOf(size.width, size.height) * 0.32f

    if (tier == AscentCeremonyTier.EARLY_FALL) {
        // Minimalist wireframe halo gently cracks & lone pawn tips 90° onto its side
        val tilt = (p / 0.45f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) } * 86f
        val ringR = unit * 0.72f
        drawArc(
            color = set.mutedDim.copy(alpha = 0.5f),
            startAngle = 25f + p * 30f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - ringR, cy - ringR),
            size = Size(ringR * 2f, ringR * 2f),
            style = Stroke(2.2f),
        )
        drawArc(
            color = set.mutedDim.copy(alpha = 0.35f),
            startAngle = 205f - p * 24f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(cx - ringR, cy - ringR),
            size = Size(ringR * 2f, ringR * 2f),
            style = Stroke(1.8f),
        )
        val pieceSz = unit * 0.85f
        drawPiece(
            piece = Piece(Side.WHITE, PieceType.PAWN),
            set = set,
            topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.48f),
            squareSize = pieceSz,
            rotationDeg = tilt,
        )
        // Lonely pulsing dot bouncing softly beside the fallen pawn
        val dotY = cy + unit * 0.38f - abs(sin(p * PI * 4.0)).toFloat() * 14f
        drawCircle(set.accent.copy(alpha = 0.75f), radius = 4.5f, center = Offset(cx + unit * 0.48f, dotY))
        return
    }

    // Podium: expanding champagne-gold constellation & radiant radial rays
    val rayCount = if (tier == AscentCeremonyTier.NEW_RECORD) 24 else 14
    val expand = (p / 0.38f).coerceIn(0f, 1f)
    for (i in 0 until rayCount) {
        val a = (i.toFloat() / rayCount) * 2f * PI.toFloat() + p * 0.35f
        val r0 = unit * 0.42f
        val r1 = unit * (0.78f + 0.42f * expand + 0.08f * sin(p * 10f + i).toFloat())
        drawLine(
            color = medal.copy(alpha = (0.16f + 0.16f * (i % 2)) * expand),
            start = Offset(cx + cos(a) * r0, cy + sin(a) * r0),
            end = Offset(cx + cos(a) * r1, cy + sin(a) * r1),
            strokeWidth = if (i % 2 == 0) 2.2f else 1.2f,
            cap = StrokeCap.Round,
        )
    }
    for (ring in 1..3) {
        val rr = unit * (0.42f + ring * 0.24f) * (0.65f + 0.35f * expand)
        drawCircle(
            color = medal.copy(alpha = 0.55f / ring),
            radius = rr,
            center = Offset(cx, cy),
            style = Stroke(width = if (ring == 1) 2.8f else 1.4f),
        )
        val orbAngle = p * (2.6f * if (ring % 2 == 0) -1f else 1f) + ring * 1.4f
        drawCircle(medal, radius = 4.5f, center = Offset(cx + cos(orbAngle) * rr, cy + sin(orbAngle) * rr))
    }

    val heroType = when (tier) {
        AscentCeremonyTier.NEW_RECORD -> PieceType.KING
        AscentCeremonyTier.MILESTONE -> PieceType.QUEEN
        AscentCeremonyTier.EARLY_FALL -> PieceType.PAWN
    }
    val pieceSz = unit * 1.05f * (0.85f + 0.15f * expand)
    drawPiece(
        piece = Piece(Side.WHITE, heroType),
        set = set,
        topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f - sin(p * PI * 2.0).toFloat() * 8f),
        squareSize = pieceSz,
    )
}

// =============================================================================
// 2. WASHI — Sumi-e Brush Ensō & Vermilion Hanko Stamp vs. Falling Maple Leaf
// =============================================================================

private fun DrawScope.drawWashiCeremony(
    p: Float,
    tier: AscentCeremonyTier,
    set: ChessSetSpec,
    medal: Color,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.36f
    val unit = minOf(size.width, size.height) * 0.32f

    if (tier == AscentCeremonyTier.EARLY_FALL) {
        // Lone crimson autumn leaf gently fluttering down past a humbly bowing sumi Pawn
        val bow = sin((p * 2.5f).coerceAtMost(1f) * PI * 0.5).toFloat() * 24f
        val pieceSz = unit * 0.92f
        drawPiece(
            piece = Piece(Side.BLACK, PieceType.PAWN),
            set = set,
            topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.45f),
            squareSize = pieceSz,
            rotationDeg = bow,
        )
        // Drifting maple leaf
        val leafX = cx - unit * 0.7f + p * unit * 1.55f + sin(p * 11f) * 28f
        val leafY = cy - unit * 0.85f + p * unit * 1.45f
        rotate(degrees = p * 260f, pivot = Offset(leafX, leafY)) {
            drawOval(Color(0xFFB3302A).copy(alpha = 0.85f), Offset(leafX - 11f, leafY - 6f), Size(22f, 12f))
        }
        // Crooked small vermilion stamp on the right
        val stampA = ((p - 0.38f) / 0.14f).coerceIn(0f, 1f)
        if (stampA > 0f) {
            rotate(degrees = 14f, pivot = Offset(cx + unit * 0.62f, cy + unit * 0.18f)) {
                drawRoundRect(
                    color = Color(0xFFB3302A).copy(alpha = 0.82f * stampA),
                    topLeft = Offset(cx + unit * 0.48f, cy + unit * 0.04f),
                    size = Size(unit * 0.28f, unit * 0.28f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(3.2f),
                )
            }
        }
        return
    }

    // Sweeping live-painted sumi-e ink ensō circle!
    val brushSweep = ((p - 0.04f) / 0.36f).coerceIn(0f, 1f) * 332f
    val ensoR = unit * 0.88f
    drawArc(
        color = Color(0xFF24211E).copy(alpha = 0.85f),
        startAngle = -110f,
        sweepAngle = brushSweep,
        useCenter = false,
        topLeft = Offset(cx - ensoR, cy - ensoR),
        size = Size(ensoR * 2f, ensoR * 2f),
        style = Stroke(width = 14f, cap = StrokeCap.Round),
    )
    drawArc(
        color = Color(0xFF24211E).copy(alpha = 0.28f),
        startAngle = -105f,
        sweepAngle = brushSweep * 0.92f,
        useCenter = false,
        topLeft = Offset(cx - ensoR + 5f, cy - ensoR + 5f),
        size = Size((ensoR - 5f) * 2f, (ensoR - 5f) * 2f),
        style = Stroke(width = 5f, cap = StrokeCap.Round),
    )

    // Drifting gold leaf flecks
    val flecks = if (tier == AscentCeremonyTier.NEW_RECORD) 26 else 14
    for (i in 0 until flecks) {
        val fx = cx + cos(i * 1.9f + p * 1.4f) * unit * (0.45f + (i % 5) * 0.20f)
        val fy = cy + sin(i * 2.3f - p * 1.2f) * unit * (0.35f + (i % 4) * 0.22f)
        rotate(degrees = p * 120f + i * 31f, pivot = Offset(fx, fy)) {
            drawRect(medal.copy(alpha = 0.65f), Offset(fx - 4f, fy - 4f), Size(8f, 8f))
        }
    }

    // Hero woodblock piece + vermilion hanko seal slam!
    val heroType = if (tier == AscentCeremonyTier.NEW_RECORD) PieceType.KING else PieceType.KNIGHT
    val pieceSz = unit * 1.02f
    drawPiece(
        piece = Piece(Side.BLACK, heroType),
        set = set,
        topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f),
        squareSize = pieceSz,
    )
    val sealProgress = ((p - 0.34f) / 0.14f).coerceIn(0f, 1f)
    if (sealProgress > 0f) {
        val sealScale = 1.65f - 0.65f * sealProgress
        val sSize = unit * 0.30f * sealScale
        val sx = cx + unit * 0.68f - sSize * 0.5f
        val sy = cy - unit * 0.52f - sSize * 0.5f
        drawRoundRect(
            color = Color(0xFFB3302A).copy(alpha = 0.90f * sealProgress),
            topLeft = Offset(sx, sy),
            size = Size(sSize, sSize),
            cornerRadius = CornerRadius(6f, 6f),
            style = Fill,
        )
        drawRoundRect(
            color = Color(0xFFFFFDF8).copy(alpha = 0.85f * sealProgress),
            topLeft = Offset(sx + 5f, sy + 5f),
            size = Size(sSize - 10f, sSize - 10f),
            cornerRadius = CornerRadius(3f, 3f),
            style = Stroke(2.2f),
        )
    }
}

// =============================================================================
// 3. WALNUT — Warm Parlor Hearth Embers & Gold Laurel vs. Rolling Fallen Pawn
// =============================================================================

private fun DrawScope.drawWalnutCeremony(
    p: Float,
    tier: AscentCeremonyTier,
    set: ChessSetSpec,
    medal: Color,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.36f
    val unit = minOf(size.width, size.height) * 0.32f

    if (tier == AscentCeremonyTier.EARLY_FALL) {
        // Warm tabletop line + Staunton wooden pawn wobbles, tips over, and rolls slowly right!
        val tableY = cy + unit * 0.42f
        drawLine(set.accentHairline, Offset(cx - unit * 1.15f, tableY), Offset(cx + unit * 1.15f, tableY), 3f)
        val rollT = ((p - 0.12f) / 0.65f).coerceIn(0f, 1f)
        val angle = (rollT * 92f).coerceAtMost(92f) + sin(rollT * PI * 3.0).toFloat() * (1f - rollT) * 14f
        val xShift = rollT * unit * 0.42f
        val pieceSz = unit * 0.92f
        drawPiece(
            piece = Piece(Side.WHITE, PieceType.PAWN),
            set = set,
            topLeft = Offset(cx - pieceSz * 0.5f + xShift, tableY - pieceSz * 0.84f),
            squareSize = pieceSz,
            rotationDeg = angle,
        )
        return
    }

    // Warm fireplace halo & rising golden woodshop embers
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(medal.copy(alpha = 0.30f), Color.Transparent),
            center = Offset(cx, cy),
            radius = unit * 1.45f,
        ),
        radius = unit * 1.45f,
        center = Offset(cx, cy),
    )
    for (i in 0 until 32) {
        val drift = (p * 1.4f + i * 0.11f) % 1f
        val ex = cx + sin(i * 2.7f + p * 3.2f) * unit * 1.15f
        val ey = cy + unit * 0.95f - drift * unit * 2.1f
        val a = sin(drift * PI).toFloat().coerceIn(0f, 1f) * 0.75f
        drawCircle(Color(0xFFF3C677).copy(alpha = a), radius = 2.5f + (i % 3) * 1.5f, center = Offset(ex, ey))
    }

    // Double turned Collector laurel ring
    val r = unit * 0.84f
    val grow = (p / 0.36f).coerceIn(0f, 1f)
    drawCircle(medal.copy(alpha = 0.75f * grow), radius = r * grow, center = Offset(cx, cy), style = Stroke(3.6f))
    drawCircle(medal.copy(alpha = 0.35f * grow), radius = r * 1.10f * grow, center = Offset(cx, cy), style = Stroke(1.5f))

    val hero = if (tier == AscentCeremonyTier.NEW_RECORD) PieceType.KING else PieceType.KNIGHT
    val pieceSz = unit * 1.08f
    drawPiece(
        piece = Piece(Side.WHITE, hero),
        set = set,
        topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f),
        squareSize = pieceSz,
    )
}

// =============================================================================
// 4. FABLE — Sunlit Storybook Confetti & Bouncing Friends vs. Dizzy Star Pawn
// =============================================================================

private fun DrawScope.drawFableCeremony(
    p: Float,
    tier: AscentCeremonyTier,
    set: ChessSetSpec,
    medal: Color,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.36f
    val unit = minOf(size.width, size.height) * 0.32f

    if (tier == AscentCeremonyTier.EARLY_FALL) {
        // Adorable dizzy storybook Pawn wobbling with orbiting comic yellow stars!
        val wobble = sin(p * PI * 7.0).toFloat() * 18f
        val pieceSz = unit * 1.05f
        drawPiece(
            piece = Piece(Side.WHITE, PieceType.PAWN),
            set = set,
            topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.45f),
            squareSize = pieceSz,
            rotationDeg = wobble,
            fableExpression = FableExpression.DAZED,
        )
        for (i in 0 until 4) {
            val a = p * 8.5f + i * (PI.toFloat() * 0.5f)
            val sx = cx + cos(a) * unit * 0.56f
            val sy = cy - unit * 0.54f + sin(a) * unit * 0.16f
            drawStarBurst(Offset(sx, sy), radius = 11f, color = Color(0xFFF3C969))
        }
        return
    }

    // Joyous storybook confetti stars + hopping happy wooden characters!
    val confettiColors = listOf(Color(0xFFE59B38), Color(0xFF83B27A), Color(0xFFE05A52), Color(0xFFF3C969), Color(0xFF5D8BD4))
    val count = if (tier == AscentCeremonyTier.NEW_RECORD) 34 else 20
    for (i in 0 until count) {
        val angle = (i * 2.39996f)
        val dist = unit * (0.35f + (i % 6) * 0.22f) * (p * 1.5f).coerceAtMost(1.1f)
        val sx = cx + cos(angle + p * 0.8f) * dist
        val sy = cy + sin(angle + p * 0.8f) * dist + p * p * unit * 0.35f
        val col = confettiColors[i % confettiColors.size]
        drawStarBurst(Offset(sx, sy), radius = 7f + (i % 3) * 3f, color = col.copy(alpha = 0.88f))
    }
    // Bouncing cheerful hero piece!
    val hop = abs(sin(p * PI * 5.0)).toFloat() * unit * 0.30f
    val pieceSz = unit * 1.08f
    val hero = if (tier == AscentCeremonyTier.NEW_RECORD) PieceType.KING else PieceType.KNIGHT
    drawPiece(
        piece = Piece(Side.WHITE, hero),
        set = set,
        topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.45f - hop),
        squareSize = pieceSz,
        rotationDeg = sin(p * PI * 5.0).toFloat() * 8f,
        fableExpression = FableExpression.NORMAL,
    )
    // Flanking happy companion pawns cheering!
    if (tier == AscentCeremonyTier.NEW_RECORD) {
        val sideSz = unit * 0.65f
        val sideHop = abs(sin(p * PI * 5.0 + 1.2)).toFloat() * unit * 0.22f
        drawPiece(Piece(Side.WHITE, PieceType.PAWN), set, Offset(cx - unit * 0.92f, cy - sideHop), sideSz, fableExpression = FableExpression.NORMAL)
        drawPiece(Piece(Side.WHITE, PieceType.PAWN), set, Offset(cx + unit * 0.30f, cy - sideHop), sideSz, fableExpression = FableExpression.NORMAL)
    }
}

// =============================================================================
// 5. RONIN — Samurai Cross-Slash & Swirling Blossoms vs. Dropped Katana Smoke!
// =============================================================================

private fun DrawScope.drawRoninCeremony(
    p: Float,
    tier: AscentCeremonyTier,
    set: ChessSetSpec,
    medal: Color,
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.36f
    val unit = minOf(size.width, size.height) * 0.32f

    if (tier == AscentCeremonyTier.EARLY_FALL) {
        // Dramatic wind-blown lone petal, comical clattering katana & startled dojo smoke puff!
        val smokeT = ((p - 0.20f) / 0.50f).coerceIn(0f, 1f)
        for (i in 0 until 5) {
            val a = i * 1.25f + 0.4f
            val puffR = (14f + (i % 3) * 9f) * (0.4f + smokeT * 0.9f)
            val dist = smokeT * unit * 0.52f
            drawCircle(
                color = Color(0xFFE6E0D4).copy(alpha = (1f - smokeT) * 0.72f),
                radius = puffR,
                center = Offset(cx + cos(a) * dist, cy + unit * 0.28f + sin(a) * dist * 0.5f),
            )
        }
        val pieceSz = unit * 0.96f
        drawPiece(
            piece = Piece(Side.WHITE, PieceType.PAWN),
            set = set,
            topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.48f),
            squareSize = pieceSz,
            rotationDeg = 22f * (p / 0.28f).coerceIn(0f, 1f),
        )
        // Dropped steel katana lying flat & bouncing once at the pawn's feet
        val dropY = cy + unit * 0.42f - abs(sin((p * 3.5f).coerceAtMost(1f) * PI)).toFloat() * 24f
        drawLine(Color(0xFF4A5564), Offset(cx - unit * 0.65f, dropY + 4f), Offset(cx + unit * 0.68f, dropY - 5f), 5.5f, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.85f), Offset(cx - unit * 0.32f, dropY + 1f), Offset(cx + unit * 0.66f, dropY - 5f), 2.5f, StrokeCap.Round)
        // Lone drifting sakura petal
        val px = cx - unit + p * unit * 2.1f
        val py = cy - unit * 0.4f + sin(p * 8f) * 32f
        rotate(p * 240f, Offset(px, py)) {
            drawOval(Color(0xFFE8A498), Offset(px - 9f, py - 4.5f), Size(18f, 9f))
        }
        return
    }

    // Epic sunlit emerald samurai victory — golden crest halo + twin luminous katana cross-slashes + 40 cherry-blossom petals!
    val haloGrow = (p / 0.34f).coerceIn(0f, 1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(medal.copy(alpha = 0.34f * haloGrow), Color(0xFF2E6B4E).copy(alpha = 0.12f * haloGrow), Color.Transparent),
            center = Offset(cx, cy),
            radius = unit * 1.48f,
        ),
        radius = unit * 1.48f,
        center = Offset(cx, cy),
    )

    // Twin luminous katana cross-slash ribbons sweeping diagonally across the sky (0.06..0.38)
    val slash1 = ((p - 0.06f) / 0.16f).coerceIn(0f, 1f)
    val slashFade1 = (1f - ((p - 0.24f) / 0.22f).coerceIn(0f, 1f))
    if (slash1 > 0f && slashFade1 > 0f) {
        val sx0 = cx - unit * 1.15f
        val sy0 = cy + unit * 0.72f
        val sx1 = sx0 + (unit * 2.30f) * slash1
        val sy1 = sy0 - (unit * 1.44f) * slash1
        drawLine(Color.White.copy(alpha = 0.92f * slashFade1), Offset(sx0, sy0), Offset(sx1, sy1), strokeWidth = 10f * slashFade1, cap = StrokeCap.Round)
        drawLine(medal.copy(alpha = 0.72f * slashFade1), Offset(sx0, sy0), Offset(sx1, sy1), strokeWidth = 18f * slashFade1, cap = StrokeCap.Round)
    }
    if (tier == AscentCeremonyTier.NEW_RECORD) {
        val slash2 = ((p - 0.16f) / 0.16f).coerceIn(0f, 1f)
        val slashFade2 = (1f - ((p - 0.34f) / 0.22f).coerceIn(0f, 1f))
        if (slash2 > 0f && slashFade2 > 0f) {
            val sx0 = cx + unit * 1.15f
            val sy0 = cy + unit * 0.72f
            val sx1 = sx0 - (unit * 2.30f) * slash2
            val sy1 = sy0 - (unit * 1.44f) * slash2
            drawLine(Color.White.copy(alpha = 0.92f * slashFade2), Offset(sx0, sy0), Offset(sx1, sy1), strokeWidth = 10f * slashFade2, cap = StrokeCap.Round)
            drawLine(Color(0xFFB9382C).copy(alpha = 0.55f * slashFade2), Offset(sx0, sy0), Offset(sx1, sy1), strokeWidth = 18f * slashFade2, cap = StrokeCap.Round)
        }
    }

    // Golden imperial samurai crest rings
    drawCircle(medal.copy(alpha = 0.80f * haloGrow), radius = unit * 0.88f * haloGrow, center = Offset(cx, cy), style = Stroke(3.6f))
    drawCircle(Color(0xFF2E6B4E).copy(alpha = 0.45f * haloGrow), radius = unit * 0.98f * haloGrow, center = Offset(cx, cy), style = Stroke(1.8f))

    // Swirling sunlit sakura petals parting in the courtyard wind
    val petalCount = if (tier == AscentCeremonyTier.NEW_RECORD) 38 else 22
    for (i in 0 until petalCount) {
        val phase = i * 1.618f
        val x = ((phase * 0.37f + p * (0.55f + (i % 4) * 0.14f)) % 1.2f - 0.1f) * size.width
        val y = ((phase * 0.53f + p * (0.28f + (i % 3) * 0.10f)) % 1.0f) * size.height * 0.72f + sin(p * 7f + phase) * 22f
        val petalCol = if (i % 3 == 0) Color(0xFFFFF5E1) else Color(0xFFE8A498)
        rotate(degrees = p * 280f + i * 47f, pivot = Offset(x, y)) {
            drawOval(petalCol.copy(alpha = 0.82f), Offset(x - 7.5f, y - 3.6f), Size(15f, 7.2f))
        }
    }

    // Rising Imperial Collector centerpiece
    val hero = when (tier) {
        AscentCeremonyTier.NEW_RECORD -> PieceType.KNIGHT
        AscentCeremonyTier.MILESTONE -> PieceType.QUEEN
        AscentCeremonyTier.EARLY_FALL -> PieceType.PAWN
    }
    val pieceSz = unit * 1.12f * (0.86f + 0.14f * haloGrow)
    drawPiece(
        piece = Piece(Side.WHITE, hero),
        set = set,
        topLeft = Offset(cx - pieceSz * 0.5f, cy - pieceSz * 0.5f - sin(p * PI * 2.0).toFloat() * 7f),
        squareSize = pieceSz,
    )
}

private fun DrawScope.drawStarBurst(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else radius * 0.42f
        val a = i * (PI / 4.0)
        val x = center.x + (cos(a) * r).toFloat()
        val y = center.y + (sin(a) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color, style = Fill)
}
