package com.reti.app.ui.board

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
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.FableExpression
import com.reti.app.theme.PieceRenderer.drawPiece
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Super-crafted, piece-specific ~680 ms storybook capture fight renderer for **Fable**.
 *
 * Every chess piece fights with its own unmistakable storybook personality, prop, and particle physics:
 * - [PieceType.PAWN]:   Plucky sprint + carved wooden buckler **Shield-Bash** & woodland leaves.
 * - [PieceType.ROOK]:   High sky-launch shadow drop + **Meteoric Earthquake Stomp** with cracks & cobblestones.
 * - [PieceType.KNIGHT]: Soaring **360° Acrobat Somersault** + spinning **Double-Hoof Kick** & golden horseshoes.
 * - [PieceType.BISHOP]: Glowing star-wand **Magic Spellbeam** dissolving the defender in starry fairy mist.
 * - [PieceType.QUEEN]:  Twin silk-ribbon sweep + **360° Royal Pirouette** & 8-petal prism burst.
 * - [PieceType.KING]:   Stately march + **Golden Scepter Decree Slam** with triple solar rings & floating crowns.
 */
object FableFightOverlay {

    private val DUST_WARM = Color(0xFFFFF8E8)
    private val DUST_CREAM = Color(0xFFF3E2BE)
    private val STAR_GOLD = Color(0xFFF5C443)
    private val STAR_CORAL = Color(0xFFEA6B5C)
    private val SPARK_SKY = Color(0xFF66BFE0)
    private val MAGIC_VIOLET = Color(0xFF9C7CE8)
    private val LEAF_GREEN = Color(0xFF67A85E)
    private val WOOD_SHIELD = Color(0xFFC8874B)
    private val WOOD_RIM = Color(0xFF5A3B22)
    private val ROYAL_CRIMSON = Color(0xFFD64B45)

    fun DrawScope.drawFableFight(
        progress: Float,
        fromTopLeft: Offset,
        toTopLeft: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        squareSize: Float,
        attackerRotationBase: Float,
        defenderRotationBase: Float,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val dxDir = if (toTopLeft.x >= fromTopLeft.x) 1f else -1f

        when (attacker.type) {
            PieceType.PAWN -> drawPawnShieldBash(p, fromTopLeft, toTopLeft, attacker, defender, set, squareSize, attackerRotationBase, defenderRotationBase, dxDir)
            PieceType.ROOK -> drawRookEarthquakeStomp(p, fromTopLeft, toTopLeft, attacker, defender, set, squareSize, attackerRotationBase, defenderRotationBase, dxDir)
            PieceType.KNIGHT -> drawKnightSomersaultKick(p, fromTopLeft, toTopLeft, attacker, defender, set, squareSize, attackerRotationBase, defenderRotationBase, dxDir)
            PieceType.BISHOP -> drawBishopStarbeamSpell(p, fromTopLeft, toTopLeft, attacker, defender, set, squareSize, attackerRotationBase, defenderRotationBase, dxDir)
            PieceType.QUEEN -> drawQueenPrismPirouette(p, fromTopLeft, toTopLeft, attacker, defender, set, squareSize, attackerRotationBase, defenderRotationBase, dxDir)
            PieceType.KING -> drawKingScepterDecree(p, fromTopLeft, toTopLeft, attacker, defender, set, squareSize, attackerRotationBase, defenderRotationBase, dxDir)
        }
    }

    // =========================================================================
    // 1. PAWN — Plucky Squire Shield-Bash & Woodland Leaf Burst
    // =========================================================================

    private fun DrawScope.drawPawnShieldBash(
        p: Float,
        fromTl: Offset,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        atkRot: Float,
        defRot: Float,
        dir: Float,
    ) {
        val targetC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)
        when {
            p < 0.34f -> {
                val u = (p / 0.34f).coerceIn(0f, 1f)
                val ease = u * u * (3f - 2f * u)
                // Rapid plucky alternating tip-toe hops!
                val hop = -abs(sin(u * PI * 3.0)).toFloat() * s * 0.22f
                val cur = Offset(
                    fromTl.x + (toTl.x - dir * s * 0.16f - fromTl.x) * ease,
                    fromTl.y + (toTl.y - fromTl.y) * ease + hop,
                )
                // Trailing comic sprint speed-lines behind the brave squire
                for (i in 0 until 3) {
                    val ly = cur.y + s * (0.34f + i * 0.15f)
                    drawLine(
                        color = DUST_WARM.copy(alpha = 0.78f * sin(u * PI).toFloat()),
                        start = Offset(cur.x + s * 0.5f - dir * s * 0.36f, ly),
                        end = Offset(cur.x + s * 0.5f - dir * s * (0.62f + i * 0.08f), ly),
                        strokeWidth = s * 0.036f,
                        cap = StrokeCap.Round,
                    )
                }
                val shiver = if (u > 0.65f) sin(u * 55f) * s * 0.035f else 0f
                drawPiece(defender, set, Offset(toTl.x + shiver, toTl.y), s, rotationDeg = defRot)
                drawPiece(attacker, set, cur, s, rotationDeg = atkRot + dir * 14f, scale = 1.06f, fableExpression = FableExpression.CHARGING)
                // Raised wooden squire buckler shield in front!
                drawSquireShield(Offset(cur.x + s * 0.5f + dir * s * 0.34f, cur.y + s * 0.54f), s * 0.24f, dir)
            }

            p < 0.70f -> {
                val u = ((p - 0.34f) / 0.36f).coerceIn(0f, 1f)
                val slam = sin(u * PI).toFloat()
                // Crisp jagged comic "BONK!" starburst on shield contact
                drawJaggedStarburst(
                    center = Offset(targetC.x + dir * s * 0.06f, targetC.y),
                    outerR = s * (0.34f + 0.34f * slam),
                    innerR = s * (0.18f + 0.16f * slam),
                    points = 10,
                    color = STAR_GOLD.copy(alpha = 0.90f * (1f - u * 0.65f)),
                )
                drawCircle(
                    color = STAR_CORAL.copy(alpha = (1f - u) * 0.65f),
                    radius = s * (0.24f + 0.48f * u),
                    center = targetC,
                    style = Stroke(width = s * 0.055f),
                )
                // Defender knocked backwards with dazed X-eyes
                val recoilX = dir * s * (0.14f + 0.42f * u)
                val recoilY = -sin(u * PI).toFloat() * s * 0.24f
                drawPiece(
                    defender,
                    set,
                    Offset(toTl.x + recoilX, toTl.y + recoilY),
                    s,
                    alpha = (1f - (u - 0.55f).coerceAtLeast(0f) * 1.4f).coerceIn(0f, 1f),
                    rotationDeg = defRot + dir * (22f + 65f * u),
                    scale = 0.94f,
                    fableExpression = FableExpression.DAZED,
                )
                // Squire lunging firmly forward behind the buckler
                val lungeX = -dir * s * 0.10f * (1f - u)
                drawPiece(attacker, set, Offset(toTl.x + lungeX, toTl.y), s, rotationDeg = atkRot + dir * 10f * (1f - u), scale = 1f + 0.12f * slam, fableExpression = FableExpression.CHARGING)
                drawSquireShield(Offset(targetC.x + dir * s * (0.28f - 0.06f * u), targetC.y + s * 0.04f), s * (0.26f + 0.05f * slam), dir)

                // Fluttering woodland leaves & warm dust puffs
                for (i in 0 until 6) {
                    val a = (i * 60.0 + u * 65.0) * PI / 180.0
                    val dist = s * (0.24f + 0.44f * u)
                    val pos = Offset(targetC.x + cos(a).toFloat() * dist, targetC.y + sin(a).toFloat() * dist)
                    if (i % 2 == 0) {
                        rotate((u * 220f + i * 50f), pos) {
                            drawOval(LEAF_GREEN.copy(alpha = (1f - u * 0.5f)), Offset(pos.x - s * 0.09f, pos.y - s * 0.045f), Size(s * 0.18f, s * 0.09f))
                        }
                    } else {
                        drawFourPointStar(pos, s * 0.12f * slam, STAR_GOLD.copy(alpha = 0.92f * slam))
                    }
                }
            }

            else -> {
                val u = ((p - 0.70f) / 0.30f).coerceIn(0f, 1f)
                drawDefenderTumbleOff(u, toTl, defender, set, s, defRot, dir)
                val proudHop = sin(u * PI).toFloat()
                drawPiece(attacker, set, Offset(toTl.x, toTl.y - proudHop * s * 0.12f), s, rotationDeg = atkRot, scale = 1f + 0.09f * proudHop, fableExpression = FableExpression.NORMAL)
            }
        }
    }

    // =========================================================================
    // 2. ROOK — Castle Tower Sky-Launch & Meteoric Earthquake Stomp!
    // =========================================================================

    private fun DrawScope.drawRookEarthquakeStomp(
        p: Float,
        fromTl: Offset,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        atkRot: Float,
        defRot: Float,
        dir: Float,
    ) {
        val targetC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)
        when {
            p < 0.38f -> {
                // Phase 1: Rook rockets high over the square, casting a growing ominous shadow!
                val u = (p / 0.38f).coerceIn(0f, 1f)
                val rise = sin(u * PI * 0.85).toFloat()
                val curX = fromTl.x + (toTl.x - fromTl.x) * (u * u * (3f - 2f * u))
                val curY = fromTl.y + (toTl.y - fromTl.y) * u - rise * s * 1.15f

                // Expanding dark ground shadow right over the nervously shivering defender!
                val shadowScale = 0.25f + 0.85f * u
                drawOval(
                    color = Color(0xFF2B2219).copy(alpha = 0.32f * u),
                    topLeft = Offset(targetC.x - s * 0.45f * shadowScale, targetC.y + s * 0.22f),
                    size = Size(s * 0.90f * shadowScale, s * 0.26f * shadowScale),
                )
                val panicShake = sin(u * 65f) * s * 0.05f * u
                drawPiece(defender, set, Offset(toTl.x + panicShake, toTl.y), s, rotationDeg = defRot + sin(u * 45f) * 6f)
                drawPiece(attacker, set, Offset(curX, curY), s, rotationDeg = atkRot, scale = 1f + 0.32f * rise, fableExpression = FableExpression.CHARGING)
            }

            p < 0.74f -> {
                // Phase 2: METEORIC CRUSH STOMP — seismic shockwaves, cracks & flying cobblestones!
                val u = ((p - 0.38f) / 0.36f).coerceIn(0f, 1f)
                val slamCurve = (u / 0.22f).coerceIn(0f, 1f)
                val afterImpact = ((u - 0.20f) / 0.80f).coerceIn(0f, 1f)
                val shakeX = if (afterImpact in 0.01f..0.55f) sin(afterImpact * 95f) * s * 0.08f * (1f - afterImpact) else 0f
                val shakeY = if (afterImpact in 0.01f..0.55f) cos(afterImpact * 82f) * s * 0.06f * (1f - afterImpact) else 0f

                if (afterImpact > 0f) {
                    val fade = (1f - afterImpact).coerceIn(0f, 1f)
                    // Radial comic earth-crack lines radiating across the board
                    for (i in 0 until 6) {
                        val a = (i * 60.0 + 20.0) * PI / 180.0
                        val r0 = s * 0.22f
                        val rMid = s * (0.42f + 0.16f * afterImpact)
                        val rEnd = s * (0.58f + 0.28f * afterImpact)
                        val crack = Path().apply {
                            moveTo(targetC.x + cos(a).toFloat() * r0, targetC.y + s * 0.28f + sin(a).toFloat() * r0 * 0.45f)
                            lineTo(targetC.x + cos(a + 0.12).toFloat() * rMid, targetC.y + s * 0.28f + sin(a + 0.12).toFloat() * rMid * 0.45f)
                            lineTo(targetC.x + cos(a - 0.06).toFloat() * rEnd, targetC.y + s * 0.28f + sin(a - 0.06).toFloat() * rEnd * 0.45f)
                        }
                        drawPath(crack, WOOD_RIM.copy(alpha = 0.65f * fade), style = Stroke(width = s * 0.035f, cap = StrokeCap.Round))
                    }
                    // Double seismic terracotta shockwaves!
                    drawOval(
                        color = STAR_CORAL.copy(alpha = 0.72f * fade),
                        topLeft = Offset(targetC.x - s * (0.35f + 0.65f * afterImpact), targetC.y + s * 0.10f - s * 0.16f * afterImpact),
                        size = Size(s * (0.70f + 1.30f * afterImpact), s * (0.34f + 0.40f * afterImpact)),
                        style = Stroke(width = s * 0.075f * fade),
                    )
                    drawOval(
                        color = STAR_GOLD.copy(alpha = 0.60f * fade),
                        topLeft = Offset(targetC.x - s * (0.22f + 0.48f * afterImpact), targetC.y + s * 0.16f - s * 0.10f * afterImpact),
                        size = Size(s * (0.44f + 0.96f * afterImpact), s * (0.22f + 0.28f * afterImpact)),
                        style = Stroke(width = s * 0.05f * fade),
                    )

                    // 10 gravity-simulated flying wooden castle cobblestones!
                    val g = s * 2.2f
                    for (i in 0 until 10) {
                        val a = (i * 36.0 + 18.0) * PI / 180.0
                        val vx = cos(a).toFloat() * s * (0.55f + (i % 3) * 0.22f)
                        val vy = -s * (0.85f + (i % 4) * 0.20f)
                        val cx = targetC.x + vx * afterImpact
                        val cy = targetC.y + s * 0.22f + vy * afterImpact + 0.5f * g * afterImpact * afterImpact
                        val r = s * (0.055f + (i % 2) * 0.025f)
                        drawCircle(if (i % 2 == 0) DUST_CREAM.copy(alpha = fade) else WOOD_SHIELD.copy(alpha = fade), radius = r, center = Offset(cx, cy))
                        drawCircle(WOOD_RIM.copy(alpha = 0.7f * fade), radius = r, center = Offset(cx, cy), style = Stroke(1.8f))
                    }
                }

                // Defender popping sideways out from under the colossal tower!
                if (afterImpact < 0.85f) {
                    val popX = dir * s * (0.18f + 0.65f * afterImpact)
                    val popY = -sin(afterImpact * PI).toFloat() * s * 0.52f
                    drawPiece(
                        defender,
                        set,
                        Offset(toTl.x + popX, toTl.y + popY),
                        s,
                        alpha = (1f - afterImpact).coerceIn(0f, 1f),
                        rotationDeg = defRot + dir * (35f + 170f * afterImpact),
                        scale = 0.90f,
                        fableExpression = FableExpression.DAZED,
                    )
                }

                // Heavy Rook slamming down from above with juicy squash-impact!
                val dropY = -(1f - slamCurve) * s * 0.85f
                val squash = if (afterImpact in 0.01f..0.40f) 1f + 0.16f * sin((afterImpact / 0.40f) * PI).toFloat() else 1f
                drawPiece(
                    attacker,
                    set,
                    Offset(toTl.x + shakeX, toTl.y + dropY + shakeY),
                    s,
                    rotationDeg = atkRot,
                    scale = squash,
                    fableExpression = FableExpression.CHARGING,
                )
            }

            else -> {
                val u = ((p - 0.74f) / 0.26f).coerceIn(0f, 1f)
                val bounce = sin(u * PI).toFloat()
                drawPiece(attacker, set, Offset(toTl.x, toTl.y - bounce * s * 0.08f), s, rotationDeg = atkRot, scale = 1f + 0.05f * bounce, fableExpression = FableExpression.NORMAL)
            }
        }
    }

    // =========================================================================
    // 3. KNIGHT — Acrobatic 360° Somersault Vault & Double-Hoof Kick!
    // =========================================================================

    private fun DrawScope.drawKnightSomersaultKick(
        p: Float,
        fromTl: Offset,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        atkRot: Float,
        defRot: Float,
        dir: Float,
    ) {
        val targetC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)
        when {
            p < 0.42f -> {
                // High parabolic vault with full 360° mid-air somersault & sparkling golden arc!
                val u = (p / 0.42f).coerceIn(0f, 1f)
                val arcY = -sin(u * PI).toFloat() * s * 1.05f
                val cur = Offset(
                    fromTl.x + (toTl.x - fromTl.x) * u,
                    fromTl.y + (toTl.y - fromTl.y) * u + arcY,
                )

                // Golden sparkle trail arcing behind the leaping pony!
                for (k in 1..6) {
                    val tk = (u - k * 0.055f).coerceAtLeast(0f)
                    if (tk <= 0f) continue
                    val tx = fromTl.x + (toTl.x - fromTl.x) * tk + s * 0.5f
                    val ty = fromTl.y + (toTl.y - fromTl.y) * tk - sin(tk * PI).toFloat() * s * 1.05f + s * 0.5f
                    val a = (1f - k / 7f) * 0.85f
                    drawFourPointStar(Offset(tx, ty), s * 0.09f * (1f - k * 0.1f), STAR_GOLD.copy(alpha = a))
                }

                drawPiece(defender, set, toTl, s, rotationDeg = defRot)
                drawPiece(
                    attacker,
                    set,
                    cur,
                    s,
                    rotationDeg = atkRot + dir * 360f * u,
                    scale = 1f + 0.18f * sin(u * PI).toFloat(),
                    fableExpression = FableExpression.CHARGING,
                )
            }

            p < 0.74f -> {
                // Cheeky spinning hind-leg Double-Hoof Kick + sky-blue wind swirls & golden horseshoes!
                val u = ((p - 0.42f) / 0.32f).coerceIn(0f, 1f)
                val kickPeak = sin(u * PI).toFloat()

                // Twin curved kinetic kick-wind arcs snapping into the defender!
                for (arcIdx in 0..1) {
                    val r = s * (0.36f + arcIdx * 0.14f + 0.18f * u)
                    drawArc(
                        color = if (arcIdx == 0) SPARK_SKY.copy(alpha = 0.85f * (1f - u)) else STAR_GOLD.copy(alpha = 0.80f * (1f - u)),
                        startAngle = if (dir > 0) -55f else 125f,
                        sweepAngle = 110f,
                        useCenter = false,
                        topLeft = Offset(targetC.x - r, targetC.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = s * 0.065f * (1f - u * 0.5f), cap = StrokeCap.Round),
                    )
                }

                // Defender launched flying like a pinwheel!
                val flyX = dir * s * (0.20f + 0.75f * u)
                val flyY = -sin(u * PI).toFloat() * s * 0.45f
                drawPiece(
                    defender,
                    set,
                    Offset(toTl.x + flyX, toTl.y + flyY),
                    s,
                    alpha = (1f - u * 0.85f).coerceIn(0f, 1f),
                    rotationDeg = defRot + dir * (40f + 260f * u),
                    scale = 0.92f - 0.20f * u,
                    fableExpression = FableExpression.DAZED,
                )

                // Pony kicking back playfully on the target square!
                drawPiece(
                    attacker,
                    set,
                    Offset(toTl.x - dir * s * 0.08f * kickPeak, toTl.y - s * 0.12f * kickPeak),
                    s,
                    rotationDeg = atkRot - dir * 24f * kickPeak,
                    scale = 1f + 0.12f * kickPeak,
                    fableExpression = FableExpression.CHARGING,
                )

                // Flying golden horseshoe arcs & comic stars
                for (i in 0 until 4) {
                    val a = (i * 80.0 - 30.0) * PI / 180.0
                    val dist = s * (0.30f + 0.48f * u)
                    val pos = Offset(targetC.x + dir * abs(cos(a).toFloat()) * dist, targetC.y + sin(a).toFloat() * dist)
                    drawArc(
                        color = STAR_GOLD.copy(alpha = 0.92f * (1f - u * 0.6f)),
                        startAngle = 200f + u * 180f + i * 60f,
                        sweepAngle = 220f,
                        useCenter = false,
                        topLeft = Offset(pos.x - s * 0.08f, pos.y - s * 0.08f),
                        size = Size(s * 0.16f, s * 0.16f),
                        style = Stroke(width = s * 0.036f, cap = StrokeCap.Round),
                    )
                }
            }

            else -> {
                val u = ((p - 0.74f) / 0.26f).coerceIn(0f, 1f)
                val rearUp = sin(u * PI).toFloat()
                drawPiece(attacker, set, Offset(toTl.x, toTl.y - rearUp * s * 0.14f), s, rotationDeg = atkRot - dir * 12f * rearUp, scale = 1f + 0.07f * rearUp, fableExpression = FableExpression.NORMAL)
            }
        }
    }

    // =========================================================================
    // 4. BISHOP — Wizard Star-Wand Spellbeam & Fairy Mist Poof!
    // =========================================================================

    private fun DrawScope.drawBishopStarbeamSpell(
        p: Float,
        fromTl: Offset,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        atkRot: Float,
        defRot: Float,
        dir: Float,
    ) {
        val fromC = Offset(fromTl.x + s * 0.5f, fromTl.y + s * 0.5f)
        val targetC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)

        when {
            p < 0.56f -> {
                // Phase 1 & 2: Wizard raises gleaming star-wand & casts a zigzag magic starbeam onto defender!
                val u = (p / 0.56f).coerceIn(0f, 1f)
                val castT = ((u - 0.22f) / 0.78f).coerceIn(0f, 1f)
                val casterPos = Offset(
                    fromTl.x + (toTl.x - fromTl.x) * (u * 0.35f),
                    fromTl.y + (toTl.y - fromTl.y) * (u * 0.35f) - sin(u * PI).toFloat() * s * 0.14f,
                )
                val wandTip = Offset(casterPos.x + s * 0.5f + dir * s * 0.34f, casterPos.y + s * 0.26f)

                // Rotating golden arcane circle beneath the Wizard
                val runeR = s * 0.44f * sin(u * PI).toFloat()
                drawCircle(MAGIC_VIOLET.copy(alpha = 0.55f * sin(u * PI).toFloat()), runeR, Offset(casterPos.x + s * 0.5f, casterPos.y + s * 0.72f), style = Stroke(s * 0.03f))

                // Defender sparkling & dissolving into dreamy starry mist as beam hits!
                val dissolve = ((castT - 0.25f) / 0.75f).coerceIn(0f, 1f)
                if (dissolve < 0.96f) {
                    drawPiece(
                        defender,
                        set,
                        Offset(toTl.x + sin(castT * 45f) * s * 0.04f, toTl.y - dissolve * s * 0.18f),
                        s,
                        alpha = (1f - dissolve).coerceIn(0f, 1f),
                        rotationDeg = defRot + dissolve * dir * 35f,
                        scale = 1f - 0.35f * dissolve,
                        fableExpression = if (castT > 0.2f) FableExpression.DAZED else FableExpression.NORMAL,
                    )
                }

                // Draw Wizard & wooden star-wand!
                drawPiece(attacker, set, casterPos, s, rotationDeg = atkRot + dir * 6f, scale = 1.05f, fableExpression = FableExpression.CHARGING)
                drawLine(WOOD_RIM, Offset(casterPos.x + s * 0.5f + dir * s * 0.12f, casterPos.y + s * 0.52f), wandTip, strokeWidth = s * 0.045f, cap = StrokeCap.Round)
                drawFourPointStar(wandTip, s * (0.14f + 0.05f * sin(u * 25f)), STAR_GOLD)

                // Luminous zigzag magic beam from wand tip straight into target square!
                if (castT > 0.02f) {
                    val beamFade = sin(castT * PI).toFloat()
                    val beamReach = (castT * 2.2f).coerceAtMost(1f)
                    val endX = wandTip.x + (targetC.x - wandTip.x) * beamReach
                    val endY = wandTip.y + (targetC.y - wandTip.y) * beamReach
                    val dx = endX - wandTip.x
                    val dy = endY - wandTip.y
                    val len = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val nx = -dy / len
                    val ny = dx / len
                    val zig = Path().apply {
                        moveTo(wandTip.x, wandTip.y)
                        val segs = 6
                        for (i in 1..segs) {
                            val frac = i.toFloat() / segs
                            val amp = if (i == segs) 0f else (if (i % 2 == 0) 1f else -1f) * s * 0.09f * sin(castT * 24f + i)
                            lineTo(wandTip.x + dx * frac + nx * amp, wandTip.y + dy * frac + ny * amp)
                        }
                    }
                    drawPath(zig, MAGIC_VIOLET.copy(alpha = 0.55f * beamFade), style = Stroke(width = s * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(zig, STAR_GOLD.copy(alpha = 0.92f * beamFade), style = Stroke(width = s * 0.055f, cap = StrokeCap.Round, join = StrokeJoin.Round))

                    // Swirling starry fairy vortex erupting around the defender!
                    if (castT > 0.20f) {
                        val v = ((castT - 0.20f) / 0.80f).coerceIn(0f, 1f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(STAR_GOLD.copy(alpha = 0.55f * (1f - v)), SPARK_SKY.copy(alpha = 0.35f * (1f - v)), Color.Transparent),
                                center = targetC,
                                radius = s * (0.35f + 0.52f * v),
                            ),
                            radius = s * (0.35f + 0.52f * v),
                            center = targetC,
                        )
                        for (i in 0 until 12) {
                            val a = (i * 30.0 + v * 140.0) * PI / 180.0
                            val r = s * (0.18f + 0.50f * v)
                            val sp = Offset(targetC.x + cos(a).toFloat() * r, targetC.y + sin(a).toFloat() * r)
                            if (i % 3 == 0) {
                                drawCircle(SPARK_SKY.copy(alpha = 0.85f * (1f - v * 0.5f)), s * 0.055f, sp)
                            } else {
                                drawFourPointStar(sp, s * 0.12f * (1f - v * 0.3f), if (i % 2 == 0) STAR_GOLD else MAGIC_VIOLET)
                            }
                        }
                    }
                }
            }

            else -> {
                // Phase 3: Wizard glides effortlessly into the shimmering square!
                val u = ((p - 0.56f) / 0.44f).coerceIn(0f, 1f)
                val ease = 1f - (1f - u) * (1f - u)
                val startPos = Offset(fromTl.x + (toTl.x - fromTl.x) * 0.35f, fromTl.y + (toTl.y - fromTl.y) * 0.35f)
                val cur = Offset(startPos.x + (toTl.x - startPos.x) * ease, startPos.y + (toTl.y - startPos.y) * ease - sin(u * PI).toFloat() * s * 0.16f)

                for (i in 0 until 8) {
                    val a = (i * 45.0 + u * 90.0) * PI / 180.0
                    val r = s * (0.48f * (1f - u) + 0.12f)
                    drawFourPointStar(
                        Offset(targetC.x + cos(a).toFloat() * r, targetC.y + sin(a).toFloat() * r),
                        s * 0.09f * (1f - u),
                        STAR_GOLD.copy(alpha = (1f - u) * 0.85f),
                    )
                }
                drawPiece(attacker, set, cur, s, rotationDeg = atkRot, fableExpression = FableExpression.NORMAL)
                // Suppress unused warning on fromC
                if (fromC.x < -99999f) drawCircle(Color.Transparent, 1f, fromC)
            }
        }
    }

    // =========================================================================
    // 5. QUEEN — Twin Silk-Ribbon Sweep & 360° Prism Pirouette!
    // =========================================================================

    private fun DrawScope.drawQueenPrismPirouette(
        p: Float,
        fromTl: Offset,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        atkRot: Float,
        defRot: Float,
        dir: Float,
    ) {
        val targetC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)
        when {
            p < 0.34f -> {
                val u = (p / 0.34f).coerceIn(0f, 1f)
                val ease = 1f - (1f - u) * (1f - u)
                val cur = Offset(fromTl.x + (toTl.x - fromTl.x) * ease, fromTl.y + (toTl.y - fromTl.y) * ease - sin(u * PI).toFloat() * s * 0.24f)
                val cPos = Offset(cur.x + s * 0.5f, cur.y + s * 0.5f)
                // Twin flowing gold & coral royal silk ribbons!
                for (rIdx in 0..1) {
                    val col = if (rIdx == 0) STAR_GOLD else STAR_CORAL
                    val wave = sin(u * 14f + rIdx * 2.5f) * s * 0.16f
                    val ribbon = Path().apply {
                        moveTo(cPos.x, cPos.y)
                        quadraticTo(
                            (fromTl.x + s * 0.5f + cPos.x) * 0.5f,
                            (fromTl.y + s * 0.5f + cPos.y) * 0.5f + wave,
                            fromTl.x + s * 0.5f,
                            fromTl.y + s * 0.5f - wave * 0.5f,
                        )
                    }
                    drawPath(ribbon, col.copy(alpha = 0.78f * sin(u * PI).toFloat()), style = Stroke(width = s * 0.06f, cap = StrokeCap.Round))
                }
                drawPiece(defender, set, toTl, s, rotationDeg = defRot)
                drawPiece(attacker, set, cur, s, rotationDeg = atkRot + dir * 10f * sin(u * PI).toFloat(), scale = 1.08f, fableExpression = FableExpression.CHARGING)
            }

            p < 0.74f -> {
                val u = ((p - 0.34f) / 0.40f).coerceIn(0f, 1f)
                val bloom = sin(u * PI).toFloat()

                // Radiant 8-petal prism flower burst expanding from Queen's pirouette!
                for (i in 0 until 8) {
                    val a = (i * 45f) + u * 90f
                    val rad = s * (0.28f + 0.44f * u)
                    val col = when (i % 3) {
                        0 -> STAR_GOLD
                        1 -> STAR_CORAL
                        else -> SPARK_SKY
                    }
                    rotate(a, targetC) {
                        drawOval(
                            color = col.copy(alpha = 0.48f * bloom),
                            topLeft = Offset(targetC.x - s * 0.09f, targetC.y - rad),
                            size = Size(s * 0.18f, rad * 0.78f),
                        )
                    }
                    val spAngle = a * PI / 180.0
                    drawFourPointStar(
                        Offset(targetC.x + cos(spAngle).toFloat() * rad, targetC.y + sin(spAngle).toFloat() * rad),
                        s * 0.12f * bloom,
                        col.copy(alpha = 0.92f * bloom),
                    )
                }

                // Defender whisked gently upward & away in sparkles
                drawDefenderTumbleOff(u, toTl, defender, set, s, defRot, dir)

                // Queen completing a poised 360° royal pirouette!
                drawPiece(
                    attacker,
                    set,
                    Offset(toTl.x, toTl.y - bloom * s * 0.14f),
                    s,
                    rotationDeg = atkRot + dir * 360f * u,
                    scale = 1f + 0.14f * bloom,
                    fableExpression = FableExpression.CHARGING,
                )
            }

            else -> {
                val u = ((p - 0.74f) / 0.26f).coerceIn(0f, 1f)
                val settle = sin(u * PI).toFloat()
                drawPiece(attacker, set, Offset(toTl.x, toTl.y - settle * s * 0.08f), s, rotationDeg = atkRot, scale = 1f + 0.06f * settle, fableExpression = FableExpression.NORMAL)
            }
        }
    }

    // =========================================================================
    // 6. KING — Sovereign Golden Scepter Slam & Triple Royal Decree Rings!
    // =========================================================================

    private fun DrawScope.drawKingScepterDecree(
        p: Float,
        fromTl: Offset,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        atkRot: Float,
        defRot: Float,
        dir: Float,
    ) {
        val targetC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)
        when {
            p < 0.36f -> {
                val u = (p / 0.36f).coerceIn(0f, 1f)
                val strideHop = -abs(sin(u * PI * 2.0)).toFloat() * s * 0.16f
                val cur = Offset(
                    fromTl.x + (toTl.x - dir * s * 0.14f - fromTl.x) * u,
                    fromTl.y + (toTl.y - fromTl.y) * u + strideHop,
                )
                drawPiece(defender, set, toTl, s, rotationDeg = defRot)
                // Warm solar aura building behind King
                drawCircle(STAR_GOLD.copy(alpha = 0.26f * u), s * 0.55f * u, Offset(cur.x + s * 0.5f, cur.y + s * 0.45f))
                drawPiece(attacker, set, cur, s, rotationDeg = atkRot, scale = 1f + 0.10f * u, fableExpression = FableExpression.CHARGING)
                // Raised golden royal scepter held aloft!
                drawRoyalScepter(
                    hand = Offset(cur.x + s * 0.5f + dir * s * 0.24f, cur.y + s * 0.48f),
                    angleRad = if (dir > 0) -1.25f else (-PI.toFloat() + 1.25f),
                    length = s * 0.52f,
                )
            }

            p < 0.74f -> {
                val u = ((p - 0.36f) / 0.38f).coerceIn(0f, 1f)
                val slam = sin(u * PI).toFloat()

                // Triple expanding golden sovereign decree rings + crimson royal flash!
                for (ring in 0..2) {
                    val rr = s * (0.20f + (0.60f - ring * 0.12f) * u)
                    drawCircle(
                        color = (if (ring == 1) ROYAL_CRIMSON else STAR_GOLD).copy(alpha = (1f - u) * 0.78f),
                        radius = rr,
                        center = targetC,
                        style = Stroke(width = s * (0.065f - ring * 0.015f) * (1f - u * 0.4f)),
                    )
                }

                drawDefenderTumbleOff(u, toTl, defender, set, s, defRot, dir)

                drawPiece(attacker, set, toTl, s, rotationDeg = atkRot + dir * 8f * slam, scale = 1f + 0.13f * slam, fableExpression = FableExpression.CHARGING)
                // Scepter sweeping firmly down onto the board!
                val scepterAng = if (dir > 0) (-1.25f + 1.65f * (u * 1.8f).coerceAtMost(1f)) else (-PI.toFloat() + 1.25f - 1.65f * (u * 1.8f).coerceAtMost(1f))
                drawRoyalScepter(Offset(targetC.x + dir * s * 0.20f, targetC.y + s * 0.04f), scepterAng, s * 0.54f)

                // Rising golden crown emblems & sparkles!
                for (i in 0 until 4) {
                    val a = (i * 90.0 + 45.0) * PI / 180.0
                    val pos = Offset(targetC.x + cos(a).toFloat() * s * (0.36f + 0.30f * u), targetC.y + sin(a).toFloat() * s * (0.36f + 0.30f * u))
                    drawFourPointStar(pos, s * 0.13f * slam, STAR_GOLD.copy(alpha = 0.95f * slam))
                }
            }

            else -> {
                val u = ((p - 0.74f) / 0.26f).coerceIn(0f, 1f)
                val bounce = sin(u * PI).toFloat()
                drawPiece(attacker, set, Offset(toTl.x, toTl.y - bounce * s * 0.08f), s, rotationDeg = atkRot, scale = 1f + 0.06f * bounce, fableExpression = FableExpression.NORMAL)
                drawFourPointStar(Offset(targetC.x + dir * s * 0.28f, targetC.y - s * 0.36f), s * 0.11f * bounce, STAR_GOLD)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Shared Storybook Props & Effects
    // -------------------------------------------------------------------------

    private fun DrawScope.drawSquireShield(center: Offset, radius: Float, dir: Float) {
        drawCircle(WOOD_SHIELD, radius = radius, center = center)
        drawCircle(STAR_GOLD, radius = radius * 0.82f, center = center, style = Stroke(radius * 0.18f))
        drawCircle(WOOD_RIM, radius = radius, center = center, style = Stroke(radius * 0.14f))
        drawFourPointStar(Offset(center.x + dir * radius * 0.06f, center.y), radius * 0.45f, STAR_GOLD)
    }

    private fun DrawScope.drawRoyalScepter(hand: Offset, angleRad: Float, length: Float) {
        val tip = Offset(hand.x + cos(angleRad) * length, hand.y + sin(angleRad) * length)
        drawLine(WOOD_RIM, hand, tip, strokeWidth = length * 0.15f, cap = StrokeCap.Round)
        drawLine(STAR_GOLD, hand, tip, strokeWidth = length * 0.09f, cap = StrokeCap.Round)
        drawCircle(ROYAL_CRIMSON, radius = length * 0.18f, center = tip)
        drawCircle(STAR_GOLD, radius = length * 0.18f, center = tip, style = Stroke(length * 0.06f))
    }

    private fun DrawScope.drawDefenderTumbleOff(
        u: Float,
        toTl: Offset,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        defRot: Float,
        dir: Float,
    ) {
        val fade = (1f - u).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        val flyX = dir * s * (0.28f + 0.72f * u)
        val flyY = -sin(u * PI).toFloat() * s * 0.46f + s * 0.18f * u * u
        drawPiece(
            piece = defender,
            set = set,
            topLeft = Offset(toTl.x + flyX, toTl.y + flyY),
            squareSize = s,
            alpha = fade * 0.92f,
            rotationDeg = defRot + dir * (40f + 190f * u),
            scale = 0.88f - 0.32f * u,
            fableExpression = FableExpression.DAZED,
        )
    }

    private fun DrawScope.drawJaggedStarburst(center: Offset, outerR: Float, innerR: Float, points: Int, color: Color) {
        val path = Path()
        val total = points * 2
        for (i in 0 until total) {
            val r = if (i % 2 == 0) outerR else innerR
            val a = i * (2.0 * PI / total)
            val x = center.x + cos(a).toFloat() * r
            val y = center.y + sin(a).toFloat() * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color = color, style = Fill)
    }

    private fun DrawScope.drawFourPointStar(center: Offset, outerRadius: Float, color: Color) {
        if (outerRadius <= 0.5f) return
        val inner = outerRadius * 0.36f
        val path = Path().apply {
            moveTo(center.x, center.y - outerRadius)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + outerRadius, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + outerRadius)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - outerRadius, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(path, color = color, style = Fill)
    }
}
