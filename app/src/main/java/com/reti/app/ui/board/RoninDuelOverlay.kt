package com.reti.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.ui.board.RoninFighterRenderer.CRIMSON_SILK
import com.reti.app.ui.board.RoninFighterRenderer.JADE_CHI
import com.reti.app.ui.board.RoninFighterRenderer.JADE_SILK
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_AMBER
import com.reti.app.ui.board.RoninFighterRenderer.STEEL_BRIGHT
import com.reti.app.ui.board.RoninFighterRenderer.STEEL_EDGE
import com.reti.app.ui.board.RoninFighterRenderer.drawBallisticSparks
import com.reti.app.ui.board.RoninFighterRenderer.drawCurvedBladeRibbon
import com.reti.app.ui.board.RoninFighterRenderer.drawDriftingPetals
import com.reti.app.ui.board.RoninFighterRenderer.drawGroundFractureAndDebris
import com.reti.app.ui.board.RoninFighterRenderer.drawImpactBurst
import com.reti.app.ui.board.RoninFighterRenderer.drawRoninWarrior
import com.reti.app.ui.board.RoninFighterRenderer.drawSteelGlint
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Super-crafted, 100% piece-specific ~1,320 ms martial-arts & samurai duel renderer for **Ronin**.
 *
 * Every chess piece fights with its own distinct martial discipline, armor, weapon, and finishing art:
 * - [PieceType.PAWN]:   **Iaijutsu Flash-Dash** — coiled low crouch, supersonic dash through defender with 4 afterimages, cinematic delayed back-to-back horizontal slash!
 * - [PieceType.KNIGHT]: **Naginata Aerial Vault** — whirling polearm spin, soaring flip-leap diving spear plunge, crescent halberd cleave!
 * - [PieceType.BISHOP]: **Sohei Monk Roundhouse & Bo-Staff** — twirling twin-ended jade staff, leaping martial high-kick with golden wind arc, emerald chi shockwave slam!
 * - [PieceType.ROOK]:   **Fortress Tetsubo Earthshaker** — armored parry, massive studded iron war-club overhead slam shattering the courtyard into flying stone debris!
 * - [PieceType.QUEEN]:  **Niten Dual-Katana Whirlwind** — simultaneous front & back blades weaving intersecting ribbons into an iconic twin-katana X-Cross Slash!
 * - [PieceType.KING]:   **Imperial Odachi Dragon Cleave** — towering two-handed greatsword raised skyward, smashing guard aside into a colossal 230° golden cleave!
 */
object RoninDuelOverlay {

    private data class DuelCtx(
        val p: Float,
        val fromTl: Offset,
        val toTl: Offset,
        val targetC: Offset,
        val groundY: Float,
        val facing: Float,
        val attacker: Piece,
        val defender: Piece,
        val set: ChessSetSpec,
        val s: Float,
        val atkRot: Float,
        val defRot: Float,
        val atkCloth: Color,
        val atkTrim: Color,
        val atkSash: Color,
        val defCloth: Color,
        val defTrim: Color,
        val defSash: Color,
    )

    fun DrawScope.drawRoninDuel(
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
        val facing = if (toTopLeft.x >= fromTopLeft.x) 1f else -1f
        val targetC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val groundY = toTopLeft.y + squareSize * 0.88f

        // Sunlit emerald arena ground shadow
        val arenaAlpha = sin(p * PI).toFloat().coerceIn(0f, 1f)
        drawOval(
            color = Color(0xFF142117).copy(alpha = 0.24f * arenaAlpha),
            topLeft = Offset(targetC.x - squareSize * 0.88f, groundY - squareSize * 0.10f),
            size = Size(squareSize * 1.76f, squareSize * 0.22f),
        )

        val ctx = DuelCtx(
            p = p,
            fromTl = fromTopLeft,
            toTl = toTopLeft,
            targetC = targetC,
            groundY = groundY,
            facing = facing,
            attacker = attacker,
            defender = defender,
            set = set,
            s = squareSize,
            atkRot = attackerRotationBase,
            defRot = defenderRotationBase,
            atkCloth = if (attacker.side == Side.WHITE) Color(0xFFF9F4E8) else Color(0xFF212732),
            atkTrim = if (attacker.side == Side.WHITE) Color(0xFFC59339) else Color(0xFFDAA84B),
            atkSash = if (attacker.side == Side.WHITE) CRIMSON_SILK else JADE_SILK,
            defCloth = if (defender.side == Side.WHITE) Color(0xFFF9F4E8) else Color(0xFF212732),
            defTrim = if (defender.side == Side.WHITE) Color(0xFFC59339) else Color(0xFFDAA84B),
            defSash = if (defender.side == Side.WHITE) CRIMSON_SILK else JADE_SILK,
        )

        when (attacker.type) {
            PieceType.PAWN -> drawPawnIaijutsuDuel(ctx)
            PieceType.KNIGHT -> drawKnightNaginataVault(ctx)
            PieceType.BISHOP -> drawBishopMonkMartialArt(ctx)
            PieceType.ROOK -> drawRookTetsuboEarthshaker(ctx)
            PieceType.QUEEN -> drawQueenDualKatanaDance(ctx)
            PieceType.KING -> drawKingOdachiDragonCleave(ctx)
        }
    }

    // =========================================================================
    // 1. PAWN — Coiled Iaijutsu Flash-Dash with 4 Afterimages & Back-to-Back Slice
    // =========================================================================

    private fun DrawScope.drawPawnIaijutsuDuel(c: DuelCtx) {
        val s = c.s
        val f = c.facing
        when {
            c.p < 0.28f -> {
                // Coiled low iaijutsu crouch, gripping katana hilt at scabbard — razor glint ticks!
                val u = (c.p / 0.28f).coerceIn(0f, 1f)
                val ease = 1f - (1f - u) * (1f - u)
                val ax = c.fromTl.x + (c.toTl.x - f * s * 0.52f - c.fromTl.x) * ease
                val ay = c.fromTl.y + (c.toTl.y - c.fromTl.y) * ease
                val pieceA = (1f - u * 1.45f).coerceIn(0f, 1f)
                val fightA = (u * 1.55f).coerceIn(0f, 1f)
                if (pieceA > 0.02f) {
                    drawPiece(c.defender, c.set, c.toTl, s, alpha = pieceA, rotationDeg = c.defRot)
                    drawPiece(c.attacker, c.set, Offset(ax, ay), s, alpha = pieceA, rotationDeg = c.atkRot)
                }
                val defRoot = Offset(c.targetC.x + f * s * (0.06f + 0.16f * ease), c.groundY)
                val atkRoot = Offset(ax + s * 0.5f, ay + s * 0.88f)
                drawDefGuard(c, defRoot, fightA, recoil = 0f, phase = u * 4f)
                drawRoninWarrior(
                    RoninFighterPose(
                        root = atkRoot,
                        facing = f,
                        torsoLean = 0.48f * ease,
                        crouch = 0.72f * ease,
                        frontArmAngle = 1.65f,
                        backArmAngle = 1.95f,
                        weaponAngle = 2.65f,
                        sashPhase = u * 5f,
                    ),
                    PieceType.PAWN, c.atkCloth, c.atkTrim, c.atkSash, s, fightA,
                )
                // Signature anime silver hilt glint right before the flash-dash!
                if (u > 0.52f) {
                    val g = sin(((u - 0.52f) / 0.48f) * PI).toFloat()
                    drawSteelGlint(Offset(atkRoot.x + f * s * 0.08f, atkRoot.y - s * 0.30f), s * 0.36f * g, g)
                }
            }

            c.p < 0.54f -> {
                // SUPERSONIC HORIZONTAL FLASH-DASH right past the defender leaving 4 afterimages!
                val u = ((c.p - 0.28f) / 0.26f).coerceIn(0f, 1f)
                val dash = 1f - (1f - u) * (1f - u) * (1f - u)
                val startX = c.targetC.x - f * s * 0.52f
                val endX = c.targetC.x + f * s * 0.62f
                val atkX = startX + (endX - startX) * dash
                val defRoot = Offset(c.targetC.x + f * s * 0.16f, c.groundY)

                drawDefGuard(c, defRoot, 1f, recoil = 0.12f * dash, phase = 5f + u * 6f)

                // 4 ghostly speed-afterimage silhouettes streaking behind the Ronin!
                for (ghost in 4 downTo 1) {
                    val gt = (dash - ghost * 0.12f).coerceAtLeast(0f)
                    if (gt <= 0.01f) continue
                    val gx = startX + (endX - startX) * gt
                    drawRoninWarrior(
                        RoninFighterPose(Offset(gx, c.groundY), f, 0.56f, 0.68f, -0.15f, 2.1f, -0.05f, sashPhase = 6f + ghost),
                        PieceType.PAWN, STEEL_EDGE, c.atkTrim, c.atkSash, s, alpha = (0.42f - ghost * 0.08f),
                    )
                }
                // Live speeding Ronin
                drawRoninWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.52f, 0.62f, -0.25f, 2.0f, -0.10f, sashPhase = 9f + u * 12f),
                    PieceType.PAWN, c.atkCloth, c.atkTrim, c.atkSash, s, alpha = 1f,
                )
                // Razor white-silver speed flash streak across the entire courtyard!
                val lineY = c.groundY - s * 0.42f
                drawLine(c.atkTrim.copy(alpha = 0.55f * (1f - u * 0.3f)), Offset(startX, lineY), Offset(atkX, lineY), strokeWidth = s * 0.085f, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = 0.96f), Offset(startX, lineY), Offset(atkX, lineY), strokeWidth = s * 0.032f, cap = StrokeCap.Round)
            }

            c.p < 0.80f -> {
                // CINEMA HITSTOP: Attacker calmly clicks katana into scabbard -> delayed horizontal slash erupts!
                val u = ((c.p - 0.54f) / 0.26f).coerceIn(0f, 1f)
                val erupt = ((u - 0.24f) / 0.76f).coerceIn(0f, 1f)
                val defRoot = Offset(c.targetC.x + f * s * (0.16f - 0.10f * erupt), c.groundY)
                val atkRoot = Offset(c.targetC.x + f * s * 0.62f, c.groundY)

                drawRoninWarrior(
                    RoninFighterPose(defRoot, -f, 0.10f - 0.68f * erupt, 0.28f + 0.48f * erupt, -0.9f - 1.0f * erupt, 0.7f, -1.2f - 1.3f * erupt, sashPhase = 12f + u * 6f),
                    c.defender.type, c.defCloth, c.defTrim, c.defSash, s, 1f,
                )
                // Attacker stands composed back-to-back, sheathing blade cleanly!
                drawRoninWarrior(
                    RoninFighterPose(atkRoot, f, 0.10f, 0.24f, 1.45f, 1.95f, 2.55f, sashPhase = 14f + u * 3f),
                    PieceType.PAWN, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                if (u < 0.35f) {
                    val g = sin((u / 0.35f) * PI).toFloat()
                    drawSteelGlint(Offset(atkRoot.x + f * s * 0.05f, atkRoot.y - s * 0.36f), s * 0.32f * g, g)
                }
                if (erupt > 0f) {
                    val slashY = c.groundY - s * 0.46f
                    val fade = (1f - erupt).coerceIn(0f, 1f)
                    val span = s * (0.45f + 0.42f * erupt)
                    drawLine(c.atkTrim.copy(alpha = 0.68f * fade), Offset(defRoot.x - span, slashY + s * 0.09f), Offset(defRoot.x + span, slashY - s * 0.09f), strokeWidth = s * 0.10f * fade, cap = StrokeCap.Round)
                    drawLine(STEEL_BRIGHT.copy(alpha = 0.98f * fade), Offset(defRoot.x - span, slashY + s * 0.09f), Offset(defRoot.x + span, slashY - s * 0.09f), strokeWidth = s * 0.036f * fade, cap = StrokeCap.Round)
                    drawImpactBurst(Offset(defRoot.x, slashY), erupt, c.atkTrim, s)
                    drawBallisticSparks(Offset(defRoot.x, slashY), erupt, 36, s, seed = 311)
                    drawDriftingPetals(Offset(defRoot.x, slashY), erupt * 0.6f, f, 12, s)
                }
            }

            else -> drawDuelFinaleResolve(c, atkStartX = c.targetC.x + f * s * 0.62f, defStartX = c.targetC.x + f * s * 0.06f)
        }
    }

    // =========================================================================
    // 2. KNIGHT — Horned Samurai Aerial Naginata Vault & Diving Spear Plunge!
    // =========================================================================

    private fun DrawScope.drawKnightNaginataVault(c: DuelCtx) {
        val s = c.s
        val f = c.facing
        when {
            c.p < 0.22f -> {
                // Whirling naginata overhead spin!
                val u = (c.p / 0.22f).coerceIn(0f, 1f)
                drawAwakenStance(c, u, weaponAngle = -1.6f + u * 6.5f, spinBlur = u)
            }

            c.p < 0.56f -> {
                // SOARING AERIAL VAULT high above defender -> steep diving spear-lance plunge!
                val u = ((c.p - 0.22f) / 0.34f).coerceIn(0f, 1f)
                val plungeT = 0.68f
                val pre = (u / plungeT).coerceIn(0f, 1f)
                val post = ((u - plungeT) / (1f - plungeT)).coerceIn(0f, 1f)
                val vaultY = -sin(pre * PI).toFloat() * s * 0.88f
                val atkX = c.targetC.x - f * s * (0.48f - 0.42f * pre)
                val defRoot = Offset(c.targetC.x + f * s * (0.28f + 0.14f * post), c.groundY)

                drawDefGuard(c, defRoot, 1f, recoil = post, phase = 5f + u * 8f)
                drawRoninWarrior(
                    RoninFighterPose(
                        root = Offset(atkX, c.groundY + vaultY),
                        facing = f,
                        torsoLean = 0.45f,
                        crouch = 0.25f,
                        frontArmAngle = -0.35f + 0.95f * pre,
                        backArmAngle = 1.6f,
                        weaponAngle = -0.55f + 1.25f * pre,
                        spinBlur = (1f - pre) * 0.8f,
                        sashPhase = 7f + u * 12f,
                    ),
                    PieceType.KNIGHT, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                // Diagonal downward lance thrust streak!
                if (pre > 0.45f) {
                    val tFade = sin(((u - 0.30f) / 0.70f).coerceIn(0f, 1f) * PI).toFloat()
                    val origin = Offset(atkX, c.groundY + vaultY - s * 0.45f)
                    val tip = Offset(defRoot.x - f * s * 0.08f, c.groundY - s * 0.42f)
                    drawLine(c.atkSash.copy(alpha = 0.55f * tFade), origin, tip, strokeWidth = s * 0.085f, cap = StrokeCap.Round)
                    drawLine(STEEL_BRIGHT.copy(alpha = 0.95f * tFade), origin, tip, strokeWidth = s * 0.032f, cap = StrokeCap.Round)
                }
                if (post > 0f) {
                    val clash = Offset(defRoot.x - f * s * 0.10f, c.groundY - s * 0.44f)
                    drawSteelGlint(clash, s * 0.38f * (1f - post), 1f - post)
                    drawBallisticSparks(clash, post, 28, s, seed = 409)
                }
            }

            c.p < 0.80f -> {
                // Upward sweeping Naginata Crescent Halberd Cleave!
                val u = ((c.p - 0.56f) / 0.24f).coerceIn(0f, 1f)
                val strike = 0.48f
                val swing = (u / strike).coerceIn(0f, 1f)
                val impact = ((u - strike) / (1f - strike)).coerceIn(0f, 1f)
                val atkRoot = Offset(c.targetC.x - f * s * (0.10f - 0.12f * swing), c.groundY)
                val defRoot = Offset(c.targetC.x + f * s * (0.34f + 0.18f * impact), c.groundY)

                drawDefHit(c, defRoot, impact, 12f + u * 8f)
                drawRoninWarrior(
                    RoninFighterPose(atkRoot, f, 0.28f, 0.36f, 0.6f - 2.3f * swing, 1.3f, 0.9f - 3.1f * swing, sashPhase = 15f + u * 10f),
                    PieceType.KNIGHT, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                drawCurvedBladeRibbon(
                    pivot = Offset(c.targetC.x, c.groundY - s * 0.46f),
                    radius = s * 0.72f,
                    startAngle = if (f > 0) 0.95f else (PI.toFloat() - 0.95f),
                    sweepAngle = -f * 2.85f * swing,
                    color = c.atkSash,
                    coreColor = STEEL_BRIGHT,
                    alpha = sin(u * PI).toFloat() * 0.92f,
                    maxWidth = s * 0.115f,
                )
                if (impact > 0f) {
                    val ic = Offset(defRoot.x - f * s * 0.06f, c.groundY - s * 0.48f)
                    drawImpactBurst(ic, impact, c.atkTrim, s)
                    drawBallisticSparks(ic, impact, 38, s, seed = 421)
                    drawDriftingPetals(ic, impact * 0.6f, f, 12, s)
                }
            }

            else -> drawDuelFinaleResolve(c, atkStartX = c.targetC.x + f * s * 0.02f, defStartX = c.targetC.x + f * s * 0.50f)
        }
    }

    // =========================================================================
    // 3. BISHOP — Sohei Monk Flying Roundhouse Kick & Bo-Staff Chi Shockwave!
    // =========================================================================

    private fun DrawScope.drawBishopMonkMartialArt(c: DuelCtx) {
        val s = c.s
        val f = c.facing
        when {
            c.p < 0.20f -> {
                val u = (c.p / 0.20f).coerceIn(0f, 1f)
                drawAwakenStance(c, u, weaponAngle = -0.8f + u * 5.8f, spinBlur = u * 0.9f)
            }

            c.p < 0.54f -> {
                // FLYING MARTIAL-ARTS HIGH ROUNDHOUSE KICK with golden wind-force arc!
                val u = ((c.p - 0.20f) / 0.34f).coerceIn(0f, 1f)
                val kickPeak = 0.56f
                val pre = (u / kickPeak).coerceIn(0f, 1f)
                val post = ((u - kickPeak) / (1f - kickPeak)).coerceIn(0f, 1f)
                val leapY = -sin(u * PI).toFloat() * s * 0.42f
                val kickExt = sin(pre * PI).toFloat()
                val atkRoot = Offset(c.targetC.x - f * s * (0.44f - 0.38f * pre), c.groundY + leapY)
                val defRoot = Offset(c.targetC.x + f * s * (0.28f + 0.18f * post), c.groundY)

                drawDefGuard(c, defRoot, 1f, recoil = post * 1.15f, phase = 5f + u * 7f)
                drawRoninWarrior(
                    RoninFighterPose(
                        root = atkRoot,
                        facing = f,
                        torsoLean = -0.22f * kickExt + 0.25f * (1f - kickExt),
                        crouch = 0.20f,
                        frontArmAngle = -1.35f,
                        backArmAngle = 1.45f,
                        weaponAngle = -2.15f,
                        frontKick = kickExt,
                        sashPhase = 7f + u * 10f,
                    ),
                    PieceType.BISHOP, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                // Pure martial-arts golden wind-force kick arc radiating off the heel!
                if (u in 0.15f..0.75f) {
                    val wa = sin(((u - 0.15f) / 0.60f) * PI).toFloat()
                    drawCurvedBladeRibbon(
                        pivot = Offset(atkRoot.x, atkRoot.y - s * 0.38f),
                        radius = s * 0.48f,
                        startAngle = if (f > 0) 0.65f else (PI.toFloat() - 0.65f),
                        sweepAngle = -f * 1.95f * pre,
                        color = JADE_CHI,
                        coreColor = STEEL_BRIGHT,
                        alpha = wa * 0.90f,
                        maxWidth = s * 0.11f,
                    )
                }
                if (post > 0f) {
                    val hitPos = Offset(defRoot.x - f * s * 0.10f, c.groundY - s * 0.50f)
                    drawImpactBurst(hitPos, post, JADE_CHI, s, ringScale = 0.55f)
                    drawBallisticSparks(hitPos, post, 24, s, seed = 505, accentTint = JADE_CHI)
                }
            }

            c.p < 0.80f -> {
                // TWIN-HANDED BO-STAFF CHI SLAM sending concentric jade & gold martial rings!
                val u = ((c.p - 0.54f) / 0.26f).coerceIn(0f, 1f)
                val slamT = 0.45f
                val pre = (u / slamT).coerceIn(0f, 1f)
                val impact = ((u - slamT) / (1f - slamT)).coerceIn(0f, 1f)
                val atkRoot = Offset(c.targetC.x - f * s * 0.14f, c.groundY)
                val defRoot = Offset(c.targetC.x + f * s * (0.36f + 0.18f * impact), c.groundY)

                drawDefHit(c, defRoot, impact, 12f + u * 9f)
                drawRoninWarrior(
                    RoninFighterPose(
                        root = atkRoot,
                        facing = f,
                        torsoLean = 0.36f * pre,
                        crouch = 0.48f * pre,
                        frontArmAngle = -1.6f + 2.2f * pre,
                        backArmAngle = 0.9f,
                        weaponAngle = -2.2f + 3.0f * pre,
                        spinBlur = (1f - pre) * 0.85f,
                        sashPhase = 15f + u * 10f,
                    ),
                    PieceType.BISHOP, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                if (impact > 0f) {
                    val ic = Offset(defRoot.x - f * s * 0.08f, c.groundY - s * 0.44f)
                    val fade = (1f - impact).coerceIn(0f, 1f)
                    // Triple concentric emerald-and-gold martial chi shockwaves!
                    for (ring in 0..2) {
                        val rr = s * (0.16f + (0.72f - ring * 0.16f) * impact)
                        drawCircle(
                            color = (if (ring == 1) c.atkTrim else JADE_CHI).copy(alpha = 0.85f * fade),
                            radius = rr,
                            center = ic,
                            style = Stroke(width = s * (0.055f - ring * 0.012f) * fade),
                        )
                    }
                    drawBallisticSparks(ic, impact, 34, s, seed = 523, accentTint = JADE_CHI)
                    drawDriftingPetals(ic, impact * 0.6f, f, 12, s)
                }
            }

            else -> drawDuelFinaleResolve(c, atkStartX = c.targetC.x - f * s * 0.14f, defStartX = c.targetC.x + f * s * 0.54f)
        }
    }

    // =========================================================================
    // 4. ROOK — Armored Fortress Guardian: Tetsubo War-Club Earthshaker!
    // =========================================================================

    private fun DrawScope.drawRookTetsuboEarthshaker(c: DuelCtx) {
        val s = c.s
        val f = c.facing
        when {
            c.p < 0.22f -> {
                val u = (c.p / 0.22f).coerceIn(0f, 1f)
                drawAwakenStance(c, u, weaponAngle = -2.35f)
            }

            c.p < 0.52f -> {
                // Armored shoulder shrugs off defender's strike -> upward tetsubo guard-breaker!
                val u = ((c.p - 0.22f) / 0.30f).coerceIn(0f, 1f)
                val clashT = 0.52f
                val pre = (u / clashT).coerceIn(0f, 1f)
                val post = ((u - clashT) / (1f - clashT)).coerceIn(0f, 1f)
                val atkRoot = Offset(c.targetC.x - f * s * (0.40f - 0.26f * pre), c.groundY)
                val defRoot = Offset(c.targetC.x + f * s * (0.28f + 0.16f * post), c.groundY)

                drawDefGuard(c, defRoot, 1f, recoil = post * 1.2f, phase = 5f + u * 6f)
                drawRoninWarrior(
                    RoninFighterPose(atkRoot, f, 0.22f, 0.44f, 0.5f - 2.2f * pre, 1.1f, 0.85f - 2.9f * pre, sashPhase = 6f + u * 6f),
                    PieceType.ROOK, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                if (post > 0f) {
                    val hit = Offset(c.targetC.x + f * s * 0.08f, c.groundY - s * 0.48f)
                    drawSteelGlint(hit, s * 0.36f * (1f - post), 1f - post, SPARK_AMBER)
                    drawBallisticSparks(hit, post, 30, s, seed = 601)
                }
            }

            c.p < 0.80f -> {
                // TWO-HANDED OVERHEAD IRON TETSUBO EARTH-SHATTER SLAM!
                val u = ((c.p - 0.52f) / 0.28f).coerceIn(0f, 1f)
                val slamT = 0.46f
                val pre = (u / slamT).coerceIn(0f, 1f)
                val impact = ((u - slamT) / (1f - slamT)).coerceIn(0f, 1f)
                val leapY = -sin(pre * PI).toFloat() * s * 0.34f
                val shakeX = if (impact in 0.01f..0.55f) sin(impact * 95f) * s * 0.065f * (1f - impact) else 0f
                val shakeY = if (impact in 0.01f..0.55f) cos(impact * 80f) * s * 0.045f * (1f - impact) else 0f

                val atkRoot = Offset(c.targetC.x - f * s * 0.14f + shakeX, c.groundY + leapY + shakeY)
                val defRoot = Offset(c.targetC.x + f * s * (0.36f + 0.16f * impact) + shakeX, c.groundY + shakeY)

                if (impact > 0f) {
                    drawGroundFractureAndDebris(Offset(c.targetC.x + f * s * 0.18f + shakeX, c.groundY + shakeY), impact, s)
                    drawImpactBurst(Offset(c.targetC.x + f * s * 0.18f + shakeX, c.groundY - s * 0.22f + shakeY), impact, SPARK_AMBER, s, ringScale = 0.82f)
                }

                drawDefHit(c, defRoot, impact, 12f + u * 8f)
                drawRoninWarrior(
                    RoninFighterPose(atkRoot, f, 0.44f * pre, 0.56f * pre, -2.1f + 2.85f * pre, 1.3f, -2.5f + 3.45f * pre, sashPhase = 14f + u * 8f),
                    PieceType.ROOK, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                drawCurvedBladeRibbon(
                    pivot = Offset(atkRoot.x, atkRoot.y - s * 0.50f),
                    radius = s * 0.68f,
                    startAngle = if (f > 0) -2.45f else (-PI.toFloat() + 2.45f),
                    sweepAngle = f * 2.85f * pre,
                    color = SPARK_AMBER,
                    coreColor = STEEL_BRIGHT,
                    alpha = sin(u * PI).toFloat() * 0.88f,
                    maxWidth = s * 0.135f,
                )
                if (impact > 0f) {
                    drawBallisticSparks(Offset(c.targetC.x + f * s * 0.18f, c.groundY - s * 0.18f), impact, 36, s, seed = 617)
                }
            }

            else -> drawDuelFinaleResolve(c, atkStartX = c.targetC.x - f * s * 0.14f, defStartX = c.targetC.x + f * s * 0.52f)
        }
    }

    // =========================================================================
    // 5. QUEEN — Empress Niten Dual-Katana Whirlwind X-Cross Slash!
    // =========================================================================

    private fun DrawScope.drawQueenDualKatanaDance(c: DuelCtx) {
        val s = c.s
        val f = c.facing
        when {
            c.p < 0.20f -> {
                val u = (c.p / 0.20f).coerceIn(0f, 1f)
                drawAwakenStance(c, u, weaponAngle = -1.9f, offhandAngle = 2.65f)
            }

            c.p < 0.52f -> {
                // High-speed dual-blade flurry with twin alternating steel & gold ribbons!
                val u = ((c.p - 0.20f) / 0.32f).coerceIn(0f, 1f)
                val flurry = sin(u * PI).toFloat()
                val atkRoot = Offset(c.targetC.x - f * s * (0.42f - 0.32f * u), c.groundY - flurry * s * 0.18f)
                val defRoot = Offset(c.targetC.x + f * s * (0.28f + 0.10f * u), c.groundY)

                drawDefGuard(c, defRoot, 1f, recoil = flurry * 0.85f, phase = 5f + u * 10f)
                drawRoninWarrior(
                    RoninFighterPose(
                        root = atkRoot,
                        facing = f,
                        torsoLean = 0.32f,
                        crouch = 0.32f,
                        frontArmAngle = -1.8f + u * 4.4f,
                        backArmAngle = 1.9f - u * 4.2f,
                        weaponAngle = -2.2f + u * 5.2f,
                        offhandWeaponAngle = 2.4f - u * 5.0f,
                        cloakBillow = 1.1f,
                        sashPhase = 7f + u * 14f,
                    ),
                    PieceType.QUEEN, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                val pivot = Offset(c.targetC.x, c.groundY - s * 0.46f)
                drawCurvedBladeRibbon(pivot, s * 0.62f, if (f > 0) -2.1f else (-PI.toFloat() + 2.1f), f * 2.4f * u, c.atkTrim, STEEL_BRIGHT, flurry * 0.88f, s * 0.095f)
                drawCurvedBladeRibbon(pivot, s * 0.52f, if (f > 0) 0.8f else (PI.toFloat() - 0.8f), -f * 2.2f * u, STEEL_EDGE, STEEL_BRIGHT, flurry * 0.80f, s * 0.080f)
                if (u > 0.35f) {
                    drawBallisticSparks(Offset(c.targetC.x + f * s * 0.08f, c.groundY - s * 0.46f), (u - 0.35f) / 0.65f, 26, s, seed = 701)
                }
            }

            c.p < 0.80f -> {
                // SIGNATURE TWIN-KATANA X-CROSS SLASH tearing diagonally across the courtyard!
                val u = ((c.p - 0.52f) / 0.28f).coerceIn(0f, 1f)
                val strikeT = 0.44f
                val pre = (u / strikeT).coerceIn(0f, 1f)
                val impact = ((u - strikeT) / (1f - strikeT)).coerceIn(0f, 1f)
                val atkRoot = Offset(c.targetC.x - f * s * (0.12f - 0.16f * pre), c.groundY - sin(pre * PI).toFloat() * s * 0.24f)
                val defRoot = Offset(c.targetC.x + f * s * (0.34f + 0.20f * impact), c.groundY)

                drawDefHit(c, defRoot, impact, 14f + u * 10f)
                drawRoninWarrior(
                    RoninFighterPose(
                        root = atkRoot,
                        facing = f,
                        torsoLean = 0.36f,
                        crouch = 0.30f,
                        frontArmAngle = -2.0f + 2.8f * pre,
                        backArmAngle = 0.8f - 2.5f * pre,
                        weaponAngle = -2.4f + 3.4f * pre,
                        offhandWeaponAngle = 1.2f - 3.2f * pre,
                        cloakBillow = 1.25f,
                        sashPhase = 16f + u * 12f,
                    ),
                    PieceType.QUEEN, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                // Twin intersecting diagonal X-slash blades!
                val xc = Offset(defRoot.x - f * s * 0.08f, c.groundY - s * 0.46f)
                val slashFade = sin(u * PI).toFloat()
                val half = s * 0.64f * pre
                drawLine(c.atkTrim.copy(alpha = 0.65f * slashFade), Offset(xc.x - half, xc.y - half * 0.72f), Offset(xc.x + half, xc.y + half * 0.72f), strokeWidth = s * 0.105f * slashFade, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = 0.98f * slashFade), Offset(xc.x - half, xc.y - half * 0.72f), Offset(xc.x + half, xc.y + half * 0.72f), strokeWidth = s * 0.036f * slashFade, cap = StrokeCap.Round)
                drawLine(c.atkSash.copy(alpha = 0.62f * slashFade), Offset(xc.x - half, xc.y + half * 0.72f), Offset(xc.x + half, xc.y - half * 0.72f), strokeWidth = s * 0.105f * slashFade, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = 0.98f * slashFade), Offset(xc.x - half, xc.y + half * 0.72f), Offset(xc.x + half, xc.y - half * 0.72f), strokeWidth = s * 0.036f * slashFade, cap = StrokeCap.Round)

                if (impact > 0f) {
                    drawImpactBurst(xc, impact, c.atkTrim, s, ringScale = 0.72f)
                    drawSteelGlint(xc, s * 0.48f * (1f - impact), 1f - impact)
                    drawBallisticSparks(xc, impact, 42, s, seed = 733)
                    drawDriftingPetals(xc, impact * 0.6f, f, 16, s)
                }
            }

            else -> drawDuelFinaleResolve(c, atkStartX = c.targetC.x + f * s * 0.04f, defStartX = c.targetC.x + f * s * 0.54f)
        }
    }

    // =========================================================================
    // 6. KING — Imperial Shogun: Two-Handed Odachi Greatsword Dragon Cleave!
    // =========================================================================

    private fun DrawScope.drawKingOdachiDragonCleave(c: DuelCtx) {
        val s = c.s
        val f = c.facing
        when {
            c.p < 0.24f -> {
                // Commanding high jodan-no-kamae stance — raising immense Odachi skyward!
                val u = (c.p / 0.24f).coerceIn(0f, 1f)
                drawAwakenStance(c, u, weaponAngle = -2.45f)
                if (u > 0.45f) {
                    val g = sin(((u - 0.45f) / 0.55f) * PI).toFloat()
                    drawSteelGlint(Offset(c.targetC.x - f * s * 0.48f, c.groundY - s * 0.92f), s * 0.36f * g, g, c.atkTrim)
                }
            }

            c.p < 0.52f -> {
                // Imperial heavy guard-break clash sending sparks cascading
                val u = ((c.p - 0.24f) / 0.28f).coerceIn(0f, 1f)
                val clash = 0.55f
                val pre = (u / clash).coerceIn(0f, 1f)
                val post = ((u - clash) / (1f - clash)).coerceIn(0f, 1f)
                val atkRoot = Offset(c.targetC.x - f * s * (0.44f - 0.24f * pre), c.groundY)
                val defRoot = Offset(c.targetC.x + f * s * (0.28f + 0.14f * post), c.groundY)

                drawDefGuard(c, defRoot, 1f, recoil = post * 1.15f, phase = 5f + u * 6f)
                drawRoninWarrior(
                    RoninFighterPose(atkRoot, f, 0.24f * pre, 0.34f, -1.8f + 1.9f * pre, 1.1f, -2.5f + 2.3f * pre, cloakBillow = 1.15f, sashPhase = 6f + u * 7f),
                    PieceType.KING, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                if (post > 0f) {
                    val hit = Offset(c.targetC.x + f * s * 0.08f, c.groundY - s * 0.50f)
                    drawSteelGlint(hit, s * 0.40f * (1f - post), 1f - post, c.atkTrim)
                    drawBallisticSparks(hit, post, 32, s, seed = 811)
                }
            }

            c.p < 0.80f -> {
                // COLOSSAL 230° GOLDEN ODACHI DRAGON CLEAVE!
                val u = ((c.p - 0.52f) / 0.28f).coerceIn(0f, 1f)
                val strikeT = 0.48f
                val pre = (u / strikeT).coerceIn(0f, 1f)
                val impact = ((u - strikeT) / (1f - strikeT)).coerceIn(0f, 1f)
                val shakeX = if (impact in 0.01f..0.48f) sin(impact * 85f) * s * 0.055f * (1f - impact) else 0f
                val atkRoot = Offset(c.targetC.x - f * s * (0.20f - 0.22f * pre) + shakeX, c.groundY)
                val defRoot = Offset(c.targetC.x + f * s * (0.34f + 0.22f * impact) + shakeX, c.groundY)

                drawDefHit(c, defRoot, impact, 14f + u * 8f)
                drawRoninWarrior(
                    RoninFighterPose(atkRoot, f, 0.38f, 0.42f, -2.2f + 3.1f * pre, 1.3f, -2.75f + 3.75f * pre, cloakBillow = 1.4f, sashPhase = 15f + u * 10f),
                    PieceType.KING, c.atkCloth, c.atkTrim, c.atkSash, s, 1f,
                )
                val pivot = Offset(c.targetC.x + shakeX, c.groundY - s * 0.46f)
                val arcFade = sin(u * PI).toFloat()
                // Triple-layered crimson -> gold -> incandescent white Dragon Cleave arc!
                drawCurvedBladeRibbon(pivot, s * 0.86f, if (f > 0) -2.75f else (-PI.toFloat() + 2.75f), f * 3.85f * pre, c.atkSash, c.atkTrim, arcFade * 0.72f, s * 0.165f)
                drawCurvedBladeRibbon(pivot, s * 0.82f, if (f > 0) -2.65f else (-PI.toFloat() + 2.65f), f * 3.70f * pre, c.atkTrim, STEEL_BRIGHT, arcFade * 0.96f, s * 0.115f)

                if (impact > 0f) {
                    val ic = Offset(defRoot.x - f * s * 0.06f, c.groundY - s * 0.48f)
                    drawImpactBurst(ic, impact, c.atkTrim, s, ringScale = 0.85f)
                    drawSteelGlint(ic, s * 0.54f * (1f - impact), 1f - impact, c.atkTrim)
                    drawBallisticSparks(ic, impact, 46, s, seed = 883)
                    drawDriftingPetals(ic, impact * 0.6f, f, 16, s)
                }
            }

            else -> drawDuelFinaleResolve(c, atkStartX = c.targetC.x + f * s * 0.02f, defStartX = c.targetC.x + f * s * 0.56f)
        }
    }

    // -------------------------------------------------------------------------
    // Shared Phase-1 Awaken & Phase-4 Resolve Choreography
    // -------------------------------------------------------------------------

    private fun DrawScope.drawAwakenStance(
        c: DuelCtx,
        u: Float,
        weaponAngle: Float,
        offhandAngle: Float = 2.4f,
        spinBlur: Float = 0f,
    ) {
        val ease = 1f - (1f - u) * (1f - u)
        val ax = c.fromTl.x + (c.toTl.x - c.facing * c.s * 0.44f - c.fromTl.x) * ease
        val ay = c.fromTl.y + (c.toTl.y - c.fromTl.y) * ease
        val pieceA = (1f - u * 1.25f).coerceIn(0f, 1f)
        val fightA = (u * 1.35f).coerceIn(0f, 1f)

        if (pieceA > 0.02f) {
            drawPiece(c.defender, c.set, c.toTl, c.s, alpha = pieceA, rotationDeg = c.defRot)
            drawPiece(c.attacker, c.set, Offset(ax, ay), c.s, alpha = pieceA, rotationDeg = c.atkRot)
        }
        val defRoot = Offset(c.targetC.x + c.facing * c.s * (0.08f + 0.20f * ease), c.groundY)
        val atkRoot = Offset(ax + c.s * 0.5f, ay + c.s * 0.88f)
        drawDefGuard(c, defRoot, fightA, recoil = 0f, phase = u * 4f)
        drawRoninWarrior(
            RoninFighterPose(
                root = atkRoot,
                facing = c.facing,
                torsoLean = 0.24f * ease,
                crouch = 0.30f * ease,
                frontArmAngle = -0.5f - 0.7f * ease,
                backArmAngle = 1.0f,
                weaponAngle = weaponAngle,
                offhandWeaponAngle = offhandAngle,
                spinBlur = spinBlur,
                sashPhase = u * 5f,
            ),
            c.attacker.type, c.atkCloth, c.atkTrim, c.atkSash, c.s, fightA,
        )
    }

    private fun DrawScope.drawDefGuard(c: DuelCtx, root: Offset, alpha: Float, recoil: Float, phase: Float) {
        drawRoninWarrior(
            RoninFighterPose(
                root = root,
                facing = -c.facing,
                torsoLean = 0.16f - 0.26f * recoil,
                crouch = 0.30f + 0.18f * recoil,
                frontArmAngle = -0.92f - 0.25f * recoil,
                backArmAngle = 0.65f,
                weaponAngle = -1.20f - 0.38f * recoil,
                sashPhase = phase,
            ),
            c.defender.type, c.defCloth, c.defTrim, c.defSash, c.s, alpha,
        )
    }

    private fun DrawScope.drawDefHit(c: DuelCtx, root: Offset, impact: Float, phase: Float) {
        drawRoninWarrior(
            RoninFighterPose(
                root = root,
                facing = -c.facing,
                torsoLean = 0.10f - 0.68f * impact,
                crouch = 0.26f + 0.46f * impact,
                frontArmAngle = -0.9f - 1.05f * impact,
                backArmAngle = 0.7f + 0.75f * impact,
                weaponAngle = -1.2f - 1.45f * impact,
                sashPhase = phase,
            ),
            c.defender.type, c.defCloth, c.defTrim, c.defSash, c.s, 1f,
        )
    }

    private fun DrawScope.drawDuelFinaleResolve(c: DuelCtx, atkStartX: Float, defStartX: Float) {
        val u = ((c.p - 0.80f) / 0.20f).coerceIn(0f, 1f)
        val fadeOut = (1f - u).coerceIn(0f, 1f)
        val settle = 1f - (1f - u) * (1f - u)

        if (fadeOut > 0.03f) {
            drawRoninWarrior(
                RoninFighterPose(
                    root = Offset(defStartX + c.facing * c.s * 0.08f * u, c.groundY),
                    facing = -c.facing,
                    torsoLean = -0.72f - 0.22f * u,
                    crouch = 0.82f,
                    frontArmAngle = -2.0f,
                    backArmAngle = 1.4f,
                    weaponAngle = -2.4f,
                    sashPhase = 20f + u * 3f,
                ),
                c.defender.type, c.defCloth, c.defTrim, c.defSash, c.s, fadeOut * 0.85f,
            )
        }

        drawDriftingPetals(
            origin = Offset(c.targetC.x + c.facing * c.s * 0.22f, c.groundY - c.s * 0.44f),
            t = 0.55f + u * 0.45f,
            facing = c.facing,
            count = 12,
            squareSize = c.s,
        )

        val fighterA = (1f - u * 1.25f).coerceIn(0f, 1f)
        val pieceA = (u * 1.18f).coerceIn(0f, 1f)
        val atkRoot = Offset(atkStartX + (c.targetC.x - atkStartX) * settle, c.groundY)
        if (fighterA > 0.02f) {
            drawRoninWarrior(
                RoninFighterPose(atkRoot, c.facing, 0.10f * (1f - settle), 0.20f * (1f - settle), 0.55f, 1.0f, 1.05f, sashPhase = 22f + u * 2f),
                c.attacker.type, c.atkCloth, c.atkTrim, c.atkSash, c.s, fighterA,
            )
        }
        if (pieceA > 0.02f) {
            drawPiece(c.attacker, c.set, c.toTl, c.s, alpha = pieceA, rotationDeg = c.atkRot)
        }
    }
}
