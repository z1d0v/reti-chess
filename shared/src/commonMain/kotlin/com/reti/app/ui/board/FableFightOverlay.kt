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
 * Super-crafted, matchup-reactive ~680 ms storybook capture fight renderer for **Fable**
 * (6 attacker personalities × 6 defender storybook wards & exits + matchup accents = 36 unique feels).
 *
 * Every attacker fights with its own unmistakable storybook prop & particle physics:
 * - [PieceType.PAWN]:   Plucky sprint + carved wooden buckler **Shield-Bash** & woodland leaves.
 * - [PieceType.ROOK]:   High sky-launch shadow drop + **Meteoric Earthquake Stomp** with cracks & cobblestones.
 * - [PieceType.KNIGHT]: Soaring **360° Acrobat Somersault** + spinning **Double-Hoof Kick** & golden horseshoes.
 * - [PieceType.BISHOP]: Glowing star-wand **Magic Spellbeam** dissolving the defender in starry fairy mist.
 * - [PieceType.QUEEN]:  Twin silk-ribbon sweep + **360° Royal Pirouette** & 8-petal prism burst.
 * - [PieceType.KING]:   Stately march + **Golden Scepter Decree Slam** with triple solar rings & floating crowns.
 *
 * And every defender braces and tumbles in character:
 * - [PieceType.PAWN]:   Trembling wooden buckler + comic sweat drops → shield & woodland leaves bounce away.
 * - [PieceType.ROOK]:   Stone battlement fortress brace → heavy stubborn topple popping loose 3 castle bricks.
 * - [PieceType.KNIGHT]: Playful hind-hoof rear-up → dizzy 540° pinwheel trailing golden horseshoes.
 * - [PieceType.BISHOP]: Glowing violet magic bubble shield → bubble POPS into fairy sparkles & floating bubbles.
 * - [PieceType.QUEEN]:  Twirling coral & gold silk veil → graceful ribbon-spiral float-away.
 * - [PieceType.KING]:   Sovereign sunburst ward → tiny golden crown hops playfully off in a comic arc!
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
                drawFableDefenderBrace(defender, set, toTl, s, defRot, dir, threat = u)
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
                // Defender knocked backwards with piece-specific storybook break & dazed expression
                drawFableDefenderDefeat(u * 0.62f, toTl, attacker, defender, set, s, defRot, dir)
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
                drawFableDefenderDefeat(0.62f + u * 0.38f, toTl, attacker, defender, set, s, defRot, dir)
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
                drawFableDefenderBrace(defender, set, toTl, s, defRot, dir, threat = u)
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

                // Defender popping sideways out from under the colossal tower in character!
                if (afterImpact < 0.95f) {
                    drawFableDefenderDefeat(afterImpact, toTl, attacker, defender, set, s, defRot, dir)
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

                drawFableDefenderBrace(defender, set, toTl, s, defRot, dir, threat = u)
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

                // Defender breaks guard & flies off in character!
                drawFableDefenderDefeat(u, toTl, attacker, defender, set, s, defRot, dir)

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

                // Defender braces with its own storybook ward, then pops/dissolves when the spellbeam hits!
                val dissolve = ((castT - 0.25f) / 0.75f).coerceIn(0f, 1f)
                if (dissolve <= 0.02f) {
                    drawFableDefenderBrace(defender, set, toTl, s, defRot, dir, threat = (u * 1.4f).coerceAtMost(1f))
                } else if (dissolve < 0.96f) {
                    drawFableDefenderDefeat(dissolve, toTl, attacker, defender, set, s, defRot, dir, magicDissolve = true)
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
                drawFableDefenderBrace(defender, set, toTl, s, defRot, dir, threat = u)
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

                // Defender breaks ward & whisks away in character!
                drawFableDefenderDefeat(u, toTl, attacker, defender, set, s, defRot, dir)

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
                drawFableDefenderBrace(defender, set, toTl, s, defRot, dir, threat = u)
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

                drawFableDefenderDefeat(u, toTl, attacker, defender, set, s, defRot, dir)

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

    // -------------------------------------------------------------------------
    // Piece-Specific Storybook Defender Braces, Pops & Exits (6 × 6 = 36 Feels)
    // -------------------------------------------------------------------------

    private fun DrawScope.drawFableDefenderBrace(
        defender: Piece,
        set: ChessSetSpec,
        toTl: Offset,
        s: Float,
        defRot: Float,
        dir: Float,
        threat: Float,
    ) {
        val t = threat.coerceIn(0f, 1f)
        val c = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)
        val guardSide = -dir // face toward incoming attacker

        when (defender.type) {
            PieceType.PAWN -> {
                // Plucky squire shivers & hoists a tiny wooden buckler shield + comic sweat drops!
                val shiver = if (t > 0.35f) sin(t * 58f) * s * 0.032f else 0f
                drawPiece(defender, set, Offset(toTl.x + shiver, toTl.y), s, rotationDeg = defRot + guardSide * 6f * t)
                if (t > 0.18f) {
                    val sa = ((t - 0.18f) / 0.30f).coerceIn(0f, 1f)
                    drawSquireShield(Offset(c.x + guardSide * s * 0.28f + shiver, c.y + s * 0.06f), s * 0.19f * sa, guardSide)
                    // Cute sky-blue comic sweat droplet flying off brow
                    drawCircle(SPARK_SKY.copy(alpha = 0.85f * sa), s * 0.042f, Offset(c.x - guardSide * s * 0.26f, c.y - s * (0.30f + 0.12f * t)))
                }
            }

            PieceType.ROOK -> {
                // Castle tower drops into a sturdy battlement crouch with stone shield plates!
                val brace = sin(t * PI * 0.65).toFloat().coerceIn(0f, 1f)
                drawPiece(defender, set, Offset(toTl.x, toTl.y + s * 0.04f * brace), s, rotationDeg = defRot, scale = 1f + 0.05f * brace)
                if (t > 0.20f) {
                    val a = ((t - 0.20f) / 0.35f).coerceIn(0f, 1f)
                    for (side in intArrayOf(-1, 1)) {
                        val bx = c.x + side * s * 0.34f
                        val by = c.y + s * 0.16f
                        drawRect(DUST_CREAM.copy(alpha = 0.90f * a), Offset(bx - s * 0.09f, by - s * 0.14f), Size(s * 0.18f, s * 0.24f))
                        drawRect(WOOD_RIM.copy(alpha = 0.78f * a), Offset(bx - s * 0.09f, by - s * 0.14f), Size(s * 0.18f, s * 0.24f), style = Stroke(2.2f))
                    }
                }
            }

            PieceType.KNIGHT -> {
                // Pony playfully rears up on hind hooves with tiny golden spark!
                val rear = sin(t * PI).toFloat()
                drawPiece(
                    defender,
                    set,
                    Offset(toTl.x, toTl.y - s * 0.10f * rear),
                    s,
                    rotationDeg = defRot - guardSide * 18f * rear,
                    scale = 1f + 0.06f * rear,
                )
                if (rear > 0.2f) {
                    drawFourPointStar(Offset(c.x + guardSide * s * 0.28f, c.y - s * 0.28f), s * 0.10f * rear, STAR_GOLD.copy(alpha = 0.85f * rear))
                }
            }

            PieceType.BISHOP -> {
                // Wizard conjures a shimmering translucent violet & starry magic bubble shield!
                drawPiece(defender, set, Offset(toTl.x, toTl.y - s * 0.04f * sin(t * PI).toFloat()), s, rotationDeg = defRot)
                val bubbleA = (t * 1.4f).coerceIn(0f, 1f)
                val r = s * (0.44f + 0.06f * sin(t * 14f))
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.Transparent, MAGIC_VIOLET.copy(alpha = 0.24f * bubbleA), SPARK_SKY.copy(alpha = 0.32f * bubbleA)),
                        center = c,
                        radius = r,
                    ),
                    radius = r,
                    center = c,
                )
                drawCircle(MAGIC_VIOLET.copy(alpha = 0.78f * bubbleA), r, c, style = Stroke(width = s * 0.036f))
                drawFourPointStar(Offset(c.x + guardSide * r * 0.75f, c.y - r * 0.45f), s * 0.11f * bubbleA, STAR_GOLD.copy(alpha = 0.92f * bubbleA))
            }

            PieceType.QUEEN -> {
                // Queen twirls a shimmering coral & gold protective silk halo!
                drawPiece(defender, set, toTl, s, rotationDeg = defRot + sin(t * 10f) * 6f, scale = 1.04f)
                val veilA = (t * 1.3f).coerceIn(0f, 1f)
                val r = s * 0.46f
                drawArc(
                    color = STAR_CORAL.copy(alpha = 0.75f * veilA),
                    startAngle = t * 180f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(c.x - r, c.y - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = s * 0.042f, cap = StrokeCap.Round),
                )
                drawArc(
                    color = STAR_GOLD.copy(alpha = 0.80f * veilA),
                    startAngle = t * 180f + 180f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(c.x - r * 0.86f, c.y - r * 0.86f),
                    size = Size(r * 1.72f, r * 1.72f),
                    style = Stroke(width = s * 0.034f, cap = StrokeCap.Round),
                )
            }

            PieceType.KING -> {
                // King holds sovereign poise behind a warm golden crown-crest sunburst!
                val a = (t * 1.3f).coerceIn(0f, 1f)
                drawCircle(STAR_GOLD.copy(alpha = 0.24f * a), s * 0.48f * a, c)
                drawPiece(defender, set, toTl, s, rotationDeg = defRot, scale = 1.03f)
                drawCircle(STAR_GOLD.copy(alpha = 0.72f * a), s * 0.44f, c, style = Stroke(width = s * 0.036f))
            }
        }
    }

    private fun DrawScope.drawFableDefenderDefeat(
        u: Float,
        toTl: Offset,
        attacker: Piece,
        defender: Piece,
        set: ChessSetSpec,
        s: Float,
        defRot: Float,
        dir: Float,
        magicDissolve: Boolean = false,
    ) {
        val t = u.coerceIn(0f, 1f)
        val fade = (1f - t).coerceIn(0f, 1f)
        if (fade <= 0.03f) return
        val originC = Offset(toTl.x + s * 0.5f, toTl.y + s * 0.5f)

        // Piece-specific trajectory & physics!
        val (flyX, flyY, spinDeg, pieceScale) = when (defender.type) {
            PieceType.PAWN -> Quad(
                dir * s * (0.20f + 0.72f * t),
                -sin(t * PI).toFloat() * s * 0.48f + s * 0.14f * t * t,
                defRot + dir * (35f + 210f * t),
                0.90f - 0.28f * t,
            )
            PieceType.ROOK -> Quad(
                // Heavy tower barely slides — stubborn topple!
                dir * s * (0.12f + 0.44f * t),
                -sin(t * PI).toFloat() * s * 0.24f + s * 0.18f * t * t,
                defRot + dir * (18f + 98f * t),
                0.96f - 0.20f * t,
            )
            PieceType.KNIGHT -> Quad(
                // Dizzy 540° acrobatic pinwheel!
                dir * s * (0.22f + 0.82f * t),
                -sin(t * PI).toFloat() * s * 0.62f + s * 0.12f * t * t,
                defRot + dir * (45f + 495f * t),
                0.92f - 0.28f * t,
            )
            PieceType.BISHOP -> Quad(
                // Starry fairy mist float-up (especially dreamy on spellbeam!)
                dir * s * (if (magicDissolve) 0.16f * t else 0.20f + 0.56f * t),
                -s * (0.20f + 0.42f * t),
                defRot + dir * (25f + 135f * t),
                0.94f - 0.42f * t,
            )
            PieceType.QUEEN -> Quad(
                // Graceful twirling ribbon float-away
                dir * s * (0.22f + 0.68f * t),
                -sin(t * PI * 0.85).toFloat() * s * 0.50f,
                defRot + dir * (30f + 320f * t),
                0.92f - 0.30f * t,
            )
            PieceType.KING -> Quad(
                // Royal tumble as tiny golden crown pops free!
                dir * s * (0.18f + 0.62f * t),
                -sin(t * PI).toFloat() * s * 0.36f + s * 0.14f * t * t,
                defRot + dir * (25f + 155f * t),
                0.94f - 0.26f * t,
            )
        }

        drawPiece(
            piece = defender,
            set = set,
            topLeft = Offset(toTl.x + flyX, toTl.y + flyY),
            squareSize = s,
            alpha = fade * 0.94f,
            rotationDeg = spinDeg,
            scale = pieceScale.coerceAtLeast(0.35f),
            fableExpression = FableExpression.DAZED,
        )

        // Piece-specific storybook exit props & bubble/brick/crown pops!
        when (defender.type) {
            PieceType.PAWN -> {
                // Mini wooden buckler bouncing cheerfully off in the opposite arc!
                val sx = originC.x - dir * s * (0.18f + 0.42f * t)
                val sy = originC.y - sin(t * PI).toFloat() * s * 0.44f + s * 0.22f * t
                drawSquireShield(Offset(sx, sy), s * 0.15f * fade.coerceAtLeast(0.35f), -dir)
            }

            PieceType.ROOK -> {
                // 3 little wooden castle cobblestones popping loose from the stubborn tower!
                for (i in 0 until 3) {
                    val a = (-65.0 + i * 55.0) * PI / 180.0
                    val bx = originC.x + dir * cos(a).toFloat() * s * (0.20f + 0.45f * t)
                    val by = originC.y + sin(a).toFloat() * s * (0.24f + 0.38f * t) + s * 0.35f * t * t
                    drawRect(DUST_CREAM.copy(alpha = fade), Offset(bx - s * 0.06f, by - s * 0.045f), Size(s * 0.12f, s * 0.09f))
                    drawRect(WOOD_RIM.copy(alpha = 0.72f * fade), Offset(bx - s * 0.06f, by - s * 0.045f), Size(s * 0.12f, s * 0.09f), style = Stroke(1.6f))
                }
            }

            PieceType.KNIGHT -> {
                // Twin spinning golden horseshoes trailing the 540° dizzy pony!
                for (i in 0 until 2) {
                    val px = originC.x + flyX * 0.55f - dir * s * (0.12f + i * 0.16f)
                    val py = originC.y + flyY * 0.65f + (i * 2 - 1) * s * 0.14f
                    drawArc(
                        color = STAR_GOLD.copy(alpha = 0.90f * fade),
                        startAngle = 190f + t * 280f + i * 110f,
                        sweepAngle = 210f,
                        useCenter = false,
                        topLeft = Offset(px - s * 0.075f, py - s * 0.075f),
                        size = Size(s * 0.15f, s * 0.15f),
                        style = Stroke(width = s * 0.032f, cap = StrokeCap.Round),
                    )
                }
            }

            PieceType.BISHOP -> {
                // Magic bubble POPS into a crisp burst of violet & sky-blue fairy bubbles!
                for (i in 0 until 8) {
                    val a = (i * 45.0 + t * 50.0) * PI / 180.0
                    val dist = s * (0.28f + 0.48f * t)
                    val bp = Offset(originC.x + cos(a).toFloat() * dist, originC.y + sin(a).toFloat() * dist)
                    if (i % 2 == 0) {
                        drawCircle(SPARK_SKY.copy(alpha = 0.80f * fade), s * (0.065f * fade + 0.015f), bp, style = Stroke(width = s * 0.022f))
                    } else {
                        drawFourPointStar(bp, s * 0.11f * fade, MAGIC_VIOLET.copy(alpha = 0.90f * fade))
                    }
                }
            }

            PieceType.QUEEN -> {
                // Swirling coral-and-gold silk ribbon spiraling off behind the Queen!
                val tail = Path().apply {
                    val qx = originC.x + flyX
                    val qy = originC.y + flyY
                    moveTo(qx, qy)
                    quadraticTo(
                        originC.x + flyX * 0.45f,
                        originC.y + flyY * 0.45f + sin(t * 16f) * s * 0.22f,
                        originC.x - dir * s * 0.12f,
                        originC.y,
                    )
                }
                drawPath(tail, STAR_CORAL.copy(alpha = 0.80f * fade), style = Stroke(width = s * 0.055f * fade, cap = StrokeCap.Round))
                drawPath(tail, STAR_GOLD.copy(alpha = 0.88f * fade), style = Stroke(width = s * 0.022f * fade, cap = StrokeCap.Round))
            }

            PieceType.KING -> {
                // Tiny golden royal crown hopping playfully off the King's head in a high comic arc!
                val cx = originC.x + flyX * 0.72f
                val cy = originC.y + flyY - s * (0.34f + sin(t * PI).toFloat() * 0.42f)
                rotate(dir * (20f + 140f * t), Offset(cx, cy)) {
                    val cw = s * 0.16f
                    val ch = s * 0.11f
                    val crown = Path().apply {
                        moveTo(cx - cw, cy + ch * 0.5f)
                        lineTo(cx - cw, cy - ch * 0.45f)
                        lineTo(cx - cw * 0.4f, cy)
                        lineTo(cx, cy - ch * 0.85f)
                        lineTo(cx + cw * 0.4f, cy)
                        lineTo(cx + cw, cy - ch * 0.45f)
                        lineTo(cx + cw, cy + ch * 0.5f)
                        close()
                    }
                    drawPath(crown, STAR_GOLD.copy(alpha = fade), style = Fill)
                    drawPath(crown, WOOD_RIM.copy(alpha = 0.78f * fade), style = Stroke(width = 1.8f, join = StrokeJoin.Round))
                }
            }
        }

        // Joyful Attacker × Defender Matchup Accents!
        val atkVal = fableRankValue(attacker.type)
        val defVal = fableRankValue(defender.type)
        when {
            // Giant-Slayer comic confetti pop (e.g. Pawn toppling Queen/Rook/King!)
            defVal - atkVal >= 2 -> {
                for (i in 0 until 6) {
                    val a = (i * 60.0 + t * 90.0) * PI / 180.0
                    val r = s * (0.22f + 0.58f * t)
                    val col = when (i % 3) {
                        0 -> STAR_GOLD
                        1 -> STAR_CORAL
                        else -> SPARK_SKY
                    }
                    drawFourPointStar(Offset(originC.x + cos(a).toFloat() * r, originC.y + sin(a).toFloat() * r), s * 0.12f * fade, col.copy(alpha = fade))
                }
            }
            // Mirror Match comic "BOING!" double-ring (Knight vs Knight, Bishop vs Bishop, etc.)
            attacker.type == defender.type -> {
                drawCircle(STAR_GOLD.copy(alpha = 0.72f * fade), s * (0.22f + 0.46f * t), originC, style = Stroke(width = s * 0.036f * fade))
                drawCircle(SPARK_SKY.copy(alpha = 0.65f * fade), s * (0.14f + 0.34f * t), originC, style = Stroke(width = s * 0.026f * fade))
            }
        }
    }

    private data class Quad(val x: Float, val y: Float, val rot: Float, val scale: Float)

    private fun fableRankValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT -> 3
        PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 10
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
