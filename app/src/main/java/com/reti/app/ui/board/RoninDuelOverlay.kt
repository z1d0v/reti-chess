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
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.ui.board.RoninFighterRenderer.CRIMSON_SILK
import com.reti.app.ui.board.RoninFighterRenderer.IRON_DARK
import com.reti.app.ui.board.RoninFighterRenderer.JADE_CHI
import com.reti.app.ui.board.RoninFighterRenderer.JADE_SILK
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_AMBER
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_HOT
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
 * Super-crafted, matchup-reactive ~1,320 ms martial-arts & samurai duel renderer for **Ronin**
 * (6 attacker disciplines × 6 defender wards/parries/falls + matchup clash synergies = 36 unique feels).
 *
 * Every attacker fights with its own martial discipline, armor, weapon, and finishing art:
 * - [PieceType.PAWN]:   **Iaijutsu Flash-Dash** — coiled low crouch, supersonic dash through defender with 4 afterimages, cinematic delayed back-to-back horizontal slash!
 * - [PieceType.KNIGHT]: **Naginata Aerial Vault** — whirling polearm spin, soaring flip-leap diving spear plunge, crescent halberd cleave!
 * - [PieceType.BISHOP]: **Sohei Monk Roundhouse & Bo-Staff** — twirling twin-ended jade staff, leaping martial high-kick with golden wind arc, emerald chi shockwave slam!
 * - [PieceType.ROOK]:   **Fortress Tetsubo Earthshaker** — armored parry, massive studded iron war-club overhead slam shattering the courtyard into flying stone debris!
 * - [PieceType.QUEEN]:  **Niten Dual-Katana Whirlwind** — simultaneous front & back blades weaving intersecting ribbons into an iconic twin-katana X-Cross Slash!
 * - [PieceType.KING]:   **Imperial Odachi Dragon Cleave** — towering two-handed greatsword raised skyward, smashing guard aside into a colossal 230° golden cleave!
 *
 * And every defender counters, breaks, and falls in character:
 * - [PieceType.PAWN]:   Low *ashigaru* cross-guard parry → *jingasa* hat pops loose on break.
 * - [PieceType.KNIGHT]: Whirling *naginata* deflection wheel → acrobatic mid-air recoil & tassel whip.
 * - [PieceType.BISHOP]: Glowing emerald *chi* ward ring → shatters into 8 jade-and-gold crystal shards.
 * - [PieceType.ROOK]:   Immovable iron *o-yoroi* fortress brace → cracking amber armor-plate flash & skid dust.
 * - [PieceType.QUEEN]:  Twin-katana *Niten* X-scissor counter-parry → blown-wide blades & billowing silk burst.
 * - [PieceType.KING]:   Sovereign upright *Odachi* royal ward → shattering golden solar halo & dignified kneel.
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

                drawDefHit(c, defRoot, erupt, 12f + u * 6f)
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

    // -------------------------------------------------------------------------
    // Piece-Specific Defender Guards, Parries, Guard-Breaks & Defeat Falls
    // -------------------------------------------------------------------------

    private fun DrawScope.drawDefGuard(c: DuelCtx, root: Offset, alpha: Float, recoil: Float, phase: Float) {
        if (alpha <= 0.02f) return
        val s = c.s
        val df = -c.facing // defender faces toward attacker
        val r = recoil.coerceIn(0f, 1.3f)

        val pose = when (c.defender.type) {
            PieceType.PAWN -> RoninFighterPose(
                // Nimble low ashigaru cross-guard holding katana & scabbard tight
                root = Offset(root.x - df * s * 0.04f * r, root.y - sin(r.coerceIn(0f, 1f) * PI).toFloat() * s * 0.06f),
                facing = df,
                torsoLean = 0.28f - 0.34f * r,
                crouch = 0.46f + 0.18f * r,
                frontArmAngle = -0.68f - 0.32f * r,
                backArmAngle = 1.45f,
                weaponAngle = -0.95f - 0.45f * r,
                sashPhase = phase * 1.15f,
            )

            PieceType.KNIGHT -> RoninFighterPose(
                // High-speed whirling naginata deflection wheel
                root = Offset(root.x - df * s * 0.03f * r, root.y),
                facing = df,
                torsoLean = 0.20f - 0.24f * r,
                crouch = 0.34f + 0.14f * r,
                frontArmAngle = -0.95f + sin(phase * 1.4f) * 0.28f,
                backArmAngle = 0.85f,
                weaponAngle = -1.15f + phase * 1.10f,
                spinBlur = (0.58f + 0.38f * r).coerceAtMost(1f),
                sashPhase = phase * 1.25f,
            )

            PieceType.BISHOP -> RoninFighterPose(
                // Sohei monk centered stance projecting spinning jade-chi staff ward
                root = root,
                facing = df,
                torsoLean = 0.08f - 0.16f * r,
                crouch = 0.24f + 0.12f * r,
                frontArmAngle = -0.55f - 0.18f * r,
                backArmAngle = 1.15f,
                weaponAngle = -1.45f + sin(phase * 1.6f) * 0.32f,
                spinBlur = (0.66f + 0.30f * r).coerceAtMost(1f),
                cloakBillow = 0.95f + 0.35f * r,
                sashPhase = phase,
            )

            PieceType.ROOK -> RoninFighterPose(
                // Immovable iron o-yoroi fortress brace resisting knockback
                root = Offset(root.x + df * s * 0.05f * r, root.y),
                facing = df,
                torsoLean = 0.26f - 0.12f * r,
                crouch = 0.56f + 0.10f * r,
                frontArmAngle = -1.10f - 0.12f * r,
                backArmAngle = 0.45f,
                weaponAngle = -1.52f - 0.14f * r,
                sashPhase = phase * 0.7f,
            )

            PieceType.QUEEN -> RoninFighterPose(
                // Empress Niten twin-katana X-scissor counter-parry
                root = root,
                facing = df,
                torsoLean = 0.18f - 0.22f * r,
                crouch = 0.28f + 0.14f * r,
                frontArmAngle = -1.12f + 0.38f * r,
                backArmAngle = 1.28f - 0.42f * r,
                weaponAngle = -1.42f + 0.55f * r,
                offhandWeaponAngle = 1.92f - 0.62f * r,
                cloakBillow = 1.10f + 0.30f * r,
                sashPhase = phase * 1.2f,
            )

            PieceType.KING -> RoninFighterPose(
                // Sovereign upright two-handed Odachi guard with Imperial poise
                root = root,
                facing = df,
                torsoLean = 0.06f - 0.14f * r,
                crouch = 0.20f + 0.12f * r,
                frontArmAngle = -1.28f - 0.18f * r,
                backArmAngle = 0.60f,
                weaponAngle = -1.62f - 0.22f * r,
                cloakBillow = 1.30f + 0.25f * r,
                sashPhase = phase * 0.9f,
            )
        }

        // Pre-warrior aura (King's sovereign halo behind the Shogun)
        if (c.defender.type == PieceType.KING) {
            val haloC = Offset(pose.root.x, pose.root.y - s * 0.56f)
            val pulse = 0.34f + 0.28f * r + 0.08f * sin(phase)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(c.defTrim.copy(alpha = 0.42f * pulse * alpha), Color.Transparent),
                    center = haloC,
                    radius = s * (0.48f + 0.12f * r),
                ),
                radius = s * (0.48f + 0.12f * r),
                center = haloC,
            )
            drawCircle(
                color = c.defTrim.copy(alpha = (0.48f + 0.35f * r) * alpha),
                radius = s * (0.34f + 0.06f * r),
                center = haloC,
                style = Stroke(width = s * 0.022f),
            )
        }

        drawRoninWarrior(pose, c.defender.type, c.defCloth, c.defTrim, c.defSash, s, alpha)

        // Piece-specific defensive ward & counter-parry VFX in front of the defender!
        val guardCenter = Offset(pose.root.x + df * s * 0.22f, pose.root.y - s * 0.44f)
        when (c.defender.type) {
            PieceType.PAWN -> if (r > 0.08f) {
                drawSteelGlint(guardCenter, s * 0.24f * r.coerceAtMost(1f), alpha * r.coerceAtMost(1f), STEEL_BRIGHT)
            }

            PieceType.KNIGHT -> {
                // Whirling polearm metallic deflection arc!
                drawCurvedBladeRibbon(
                    pivot = guardCenter,
                    radius = s * 0.34f,
                    startAngle = if (df > 0) -1.25f + phase * 0.4f else (PI.toFloat() + 1.25f - phase * 0.4f),
                    sweepAngle = df * 2.1f,
                    color = c.defSash,
                    coreColor = STEEL_EDGE,
                    alpha = (0.42f + 0.46f * r.coerceAtMost(1f)) * alpha,
                    maxWidth = s * 0.055f,
                )
                if (r > 0.12f) {
                    drawSteelGlint(guardCenter, s * 0.30f * r.coerceAtMost(1f), alpha, c.defTrim)
                }
            }

            PieceType.BISHOP -> {
                // Translucent Sohei monk emerald-chi barrier ward with inner sacred diamond!
                val wardR = s * (0.34f + 0.08f * r + 0.02f * sin(phase * 1.5f))
                val wardAlpha = (0.58f + 0.36f * r.coerceAtMost(1f)) * alpha
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(JADE_CHI.copy(alpha = 0.26f * wardAlpha), JADE_CHI.copy(alpha = 0.08f * wardAlpha), Color.Transparent),
                        center = guardCenter,
                        radius = wardR,
                    ),
                    radius = wardR,
                    center = guardCenter,
                )
                drawCircle(
                    color = JADE_CHI.copy(alpha = 0.85f * wardAlpha),
                    radius = wardR,
                    center = guardCenter,
                    style = Stroke(width = s * (0.028f + 0.018f * r.coerceAtMost(1f))),
                )
                // Inner rotating sacred chi rune diamond
                val rune = Path().apply {
                    for (k in 0 until 4) {
                        val a = k * (PI / 2.0) + phase * 0.22
                        val px = guardCenter.x + cos(a).toFloat() * wardR * 0.72f
                        val py = guardCenter.y + sin(a).toFloat() * wardR * 0.72f
                        if (k == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(rune, c.defTrim.copy(alpha = 0.65f * wardAlpha), style = Stroke(width = s * 0.016f, join = StrokeJoin.Round))
            }

            PieceType.ROOK -> {
                // Heavy iron-plate fortress wall arc + heel skid dust when pressed!
                val arcR = s * 0.38f
                drawArc(
                    color = SPARK_AMBER.copy(alpha = (0.36f + 0.56f * r.coerceAtMost(1f)) * alpha),
                    startAngle = if (df > 0) -62f else 118f,
                    sweepAngle = 124f,
                    useCenter = false,
                    topLeft = Offset(guardCenter.x - arcR, guardCenter.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = s * (0.044f + 0.026f * r.coerceAtMost(1f)), cap = StrokeCap.Round),
                )
                if (r > 0.12f) {
                    for (k in 0 until 3) {
                        val dx = -df * s * (0.14f + k * 0.09f) * r
                        drawCircle(
                            color = Color(0xFFD8D1C2).copy(alpha = 0.55f * r.coerceAtMost(1f) * alpha),
                            radius = s * (0.045f + k * 0.016f),
                            center = Offset(pose.root.x + dx, pose.root.y - s * 0.04f),
                        )
                    }
                }
            }

            PieceType.QUEEN -> {
                // Flashing X-scissor twin-katana steel parry!
                val span = s * (0.24f + 0.14f * r.coerceAtMost(1f))
                val parryA = (0.38f + 0.58f * r.coerceAtMost(1f)) * alpha
                drawLine(c.defTrim.copy(alpha = 0.75f * parryA), Offset(guardCenter.x - span, guardCenter.y - span * 0.75f), Offset(guardCenter.x + span, guardCenter.y + span * 0.75f), strokeWidth = s * 0.042f, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = parryA), Offset(guardCenter.x - span, guardCenter.y + span * 0.75f), Offset(guardCenter.x + span, guardCenter.y - span * 0.75f), strokeWidth = s * 0.032f, cap = StrokeCap.Round)
                if (r > 0.15f) {
                    drawSteelGlint(guardCenter, s * 0.34f * r.coerceAtMost(1f), parryA, SPARK_HOT)
                }
            }

            PieceType.KING -> if (r > 0.10f) {
                drawSteelGlint(guardCenter, s * 0.38f * r.coerceAtMost(1f), alpha, c.defTrim)
            }
        }
    }

    private fun DrawScope.drawDefHit(c: DuelCtx, root: Offset, impact: Float, phase: Float) {
        val s = c.s
        val df = -c.facing
        val imp = impact.coerceIn(0f, 1f)
        val fade = (1f - imp).coerceIn(0f, 1f)

        val pose = when (c.defender.type) {
            PieceType.PAWN -> RoninFighterPose(
                root = Offset(root.x - df * s * 0.08f * imp, root.y - sin(imp * PI).toFloat() * s * 0.12f),
                facing = df,
                torsoLean = 0.06f - 0.82f * imp,
                crouch = 0.32f + 0.50f * imp,
                frontArmAngle = -0.8f - 1.25f * imp,
                backArmAngle = 0.8f + 0.9f * imp,
                weaponAngle = -1.1f - 1.65f * imp,
                sashPhase = phase * 1.2f,
            )

            PieceType.KNIGHT -> RoninFighterPose(
                // Acrobatic mid-air backward vault recoil!
                root = Offset(root.x - df * s * 0.10f * imp, root.y - sin(imp * PI).toFloat() * s * 0.30f),
                facing = df,
                torsoLean = -0.05f - 0.76f * imp,
                crouch = 0.22f + 0.38f * imp,
                frontArmAngle = -1.2f - 1.1f * imp,
                backArmAngle = 1.1f + 0.7f * imp,
                weaponAngle = -1.4f - 2.2f * imp,
                spinBlur = fade * 0.5f,
                sashPhase = phase * 1.4f,
            )

            PieceType.BISHOP -> RoninFighterPose(
                // Monk pushed smoothly back through shattering emerald chi!
                root = Offset(root.x - df * s * 0.06f * imp, root.y - sin(imp * PI).toFloat() * s * 0.14f),
                facing = df,
                torsoLean = 0.04f - 0.58f * imp,
                crouch = 0.22f + 0.36f * imp,
                frontArmAngle = -0.7f - 1.15f * imp,
                backArmAngle = 0.9f + 0.8f * imp,
                weaponAngle = -1.4f - 1.2f * imp,
                cloakBillow = 1.45f,
                sashPhase = phase * 1.3f,
            )

            PieceType.ROOK -> RoninFighterPose(
                // Heavy armored fortress stagger — resists flying far, skids heavily!
                root = Offset(root.x + df * s * 0.07f * imp, root.y),
                facing = df,
                torsoLean = 0.14f - 0.48f * imp,
                crouch = 0.50f + 0.28f * imp,
                frontArmAngle = -1.0f - 0.72f * imp,
                backArmAngle = 0.5f + 0.55f * imp,
                weaponAngle = -1.4f - 0.95f * imp,
                sashPhase = phase * 0.8f,
            )

            PieceType.QUEEN -> RoninFighterPose(
                // Twin blades blown wide apart in dramatic silk whirlwind!
                root = Offset(root.x - df * s * 0.08f * imp, root.y - sin(imp * PI).toFloat() * s * 0.16f),
                facing = df,
                torsoLean = 0.08f - 0.66f * imp,
                crouch = 0.24f + 0.42f * imp,
                frontArmAngle = -1.3f - 1.15f * imp,
                backArmAngle = 1.3f + 1.10f * imp,
                weaponAngle = -1.5f - 1.45f * imp,
                offhandWeaponAngle = 1.8f + 1.30f * imp,
                cloakBillow = 1.55f,
                sashPhase = phase * 1.4f,
            )

            PieceType.KING -> RoninFighterPose(
                // Sovereign staggered with billowing royal cloak!
                root = Offset(root.x - df * s * 0.04f * imp, root.y),
                facing = df,
                torsoLean = 0.05f - 0.54f * imp,
                crouch = 0.22f + 0.40f * imp,
                frontArmAngle = -1.2f - 0.95f * imp,
                backArmAngle = 0.7f + 0.75f * imp,
                weaponAngle = -1.5f - 1.15f * imp,
                cloakBillow = 1.65f,
                sashPhase = phase * 1.1f,
            )
        }

        drawRoninWarrior(pose, c.defender.type, c.defCloth, c.defTrim, c.defSash, s, 1f)

        // Piece-specific guard-break VFX!
        if (imp > 0.02f) {
            val center = Offset(pose.root.x + df * s * 0.08f, pose.root.y - s * 0.46f)
            when (c.defender.type) {
                PieceType.PAWN -> {
                    // Conical jingasa hat spinning playfully off the defeated foot-soldier!
                    val hatX = pose.root.x - df * s * (0.14f + 0.42f * imp)
                    val hatY = pose.root.y - s * (0.76f + sin(imp * PI).toFloat() * 0.34f)
                    val hw = s * 0.15f
                    val hat = Path().apply {
                        moveTo(hatX, hatY - s * 0.08f)
                        lineTo(hatX + hw, hatY + s * 0.04f)
                        lineTo(hatX - hw, hatY + s * 0.04f)
                        close()
                    }
                    drawPath(hat, c.defCloth.copy(alpha = fade), style = Fill)
                    drawPath(hat, c.defTrim.copy(alpha = fade), style = Stroke(width = s * 0.020f, join = StrokeJoin.Round))
                }

                PieceType.KNIGHT -> {
                    // Whipping crimson naginata tassel streamer flying free!
                    val ribbon = Path().apply {
                        val rx = center.x - df * s * 0.15f * imp
                        val ry = center.y - s * 0.14f * imp
                        moveTo(rx, ry)
                        quadraticTo(
                            rx - df * s * 0.28f,
                            ry - s * 0.22f * sin(imp * 12f),
                            rx - df * s * (0.48f + 0.22f * imp),
                            ry + s * 0.12f * cos(imp * 10f),
                        )
                    }
                    drawPath(ribbon, c.defSash.copy(alpha = 0.90f * fade), style = Stroke(width = s * 0.042f * fade, cap = StrokeCap.Round))
                }

                PieceType.BISHOP -> {
                    // Emerald chi barrier SHATTERS into 8 radiating jade & gold diamond shards!
                    for (k in 0 until 8) {
                        val a = (k * 45.0 + 22.5) * PI / 180.0
                        val dist = s * (0.24f + 0.56f * imp)
                        val sx = center.x + cos(a).toFloat() * dist
                        val sy = center.y + sin(a).toFloat() * dist
                        val sr = s * (0.075f * fade + 0.015f)
                        val shard = Path().apply {
                            moveTo(sx + cos(a).toFloat() * sr * 1.4f, sy + sin(a).toFloat() * sr * 1.4f)
                            lineTo(sx - sin(a).toFloat() * sr * 0.6f, sy + cos(a).toFloat() * sr * 0.6f)
                            lineTo(sx - cos(a).toFloat() * sr * 1.1f, sy - sin(a).toFloat() * sr * 1.1f)
                            lineTo(sx + sin(a).toFloat() * sr * 0.6f, sy - cos(a).toFloat() * sr * 0.6f)
                            close()
                        }
                        drawPath(shard, (if (k % 2 == 0) JADE_CHI else c.defTrim).copy(alpha = 0.92f * fade), style = Fill)
                    }
                    drawCircle(JADE_CHI.copy(alpha = 0.72f * fade), s * (0.28f + 0.46f * imp), center, style = Stroke(width = s * 0.036f * fade))
                }

                PieceType.ROOK -> {
                    // Cracking iron o-yoroi plate fracture + heavy boot skid dust clouds!
                    for (k in 0 until 5) {
                        val a = (k * 72.0 - 30.0) * PI / 180.0
                        drawLine(
                            color = SPARK_AMBER.copy(alpha = 0.92f * fade),
                            start = Offset(center.x + cos(a).toFloat() * s * 0.12f, center.y + sin(a).toFloat() * s * 0.12f),
                            end = Offset(center.x + cos(a).toFloat() * s * (0.34f + 0.24f * imp), center.y + sin(a).toFloat() * s * (0.34f + 0.24f * imp)),
                            strokeWidth = s * 0.036f * fade,
                            cap = StrokeCap.Round,
                        )
                    }
                    for (k in 0 until 4) {
                        val dx = -df * s * (0.12f + k * 0.13f * imp)
                        drawCircle(Color(0xFFD8D1C2).copy(alpha = 0.65f * fade), s * (0.06f + k * 0.022f), Offset(pose.root.x + dx, pose.root.y - s * 0.06f * imp))
                    }
                }

                PieceType.QUEEN -> {
                    // Twin swirling royal silk ribbons bursting outward!
                    drawCurvedBladeRibbon(center, s * (0.40f + 0.24f * imp), -1.8f + imp * 2.2f, 2.6f, c.defSash, c.defTrim, fade * 0.85f, s * 0.065f)
                    drawCurvedBladeRibbon(center, s * (0.34f + 0.20f * imp), 1.4f - imp * 2.0f, -2.4f, c.defTrim, STEEL_BRIGHT, fade * 0.78f, s * 0.050f)
                }

                PieceType.KING -> {
                    // Shattering golden sovereign solar halo rays!
                    drawCircle(c.defTrim.copy(alpha = 0.88f * fade), s * (0.30f + 0.54f * imp), center, style = Stroke(width = s * 0.052f * fade))
                    for (k in 0 until 6) {
                        val a = (k * 60.0 + imp * 30.0) * PI / 180.0
                        drawLine(
                            color = SPARK_HOT.copy(alpha = 0.85f * fade),
                            start = Offset(center.x + cos(a).toFloat() * s * 0.20f, center.y + sin(a).toFloat() * s * 0.20f),
                            end = Offset(center.x + cos(a).toFloat() * s * (0.50f + 0.34f * imp), center.y + sin(a).toFloat() * s * (0.50f + 0.34f * imp)),
                            strokeWidth = s * 0.030f * fade,
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // True Attacker × Defender Matchup Synergy Accents!
            drawMatchupSynergyAccent(c, center, imp)
        }
    }

    private fun DrawScope.drawMatchupSynergyAccent(c: DuelCtx, clashCenter: Offset, imp: Float) {
        val fade = (1f - imp).coerceIn(0f, 1f)
        if (fade <= 0.04f) return
        val s = c.s
        val atkVal = pieceRankValue(c.attacker.type)
        val defVal = pieceRankValue(c.defender.type)

        when {
            // 1. Giant-Slayer Upset (e.g., Pawn slaying Queen/Rook/Bishop/Knight, or Minor slaying Queen)
            defVal - atkVal >= 2 -> {
                drawSteelGlint(clashCenter, s * (0.44f + 0.24f * imp) * fade, fade, SPARK_HOT)
                drawCircle(c.atkTrim.copy(alpha = 0.80f * fade), s * (0.24f + 0.62f * imp), clashCenter, style = Stroke(width = s * 0.032f * fade))
            }

            // 2. Mirror Master Duel (same class vs same class — twin gold/steel resonance ring)
            c.attacker.type == c.defender.type -> {
                drawCircle(STEEL_BRIGHT.copy(alpha = 0.82f * fade), s * (0.20f + 0.56f * imp), clashCenter, style = Stroke(width = s * 0.034f * fade))
                drawCircle(c.atkTrim.copy(alpha = 0.72f * fade), s * (0.14f + 0.42f * imp), clashCenter, style = Stroke(width = s * 0.024f * fade))
            }

            // 3. Heavy Titan Clash (Rook/King vs Rook/King — extra seismic iron-dust shockwave)
            (c.attacker.type == PieceType.ROOK || c.attacker.type == PieceType.KING) &&
                (c.defender.type == PieceType.ROOK || c.defender.type == PieceType.KING) -> {
                drawOval(
                    color = SPARK_AMBER.copy(alpha = 0.75f * fade),
                    topLeft = Offset(clashCenter.x - s * (0.36f + 0.55f * imp), c.groundY - s * 0.14f),
                    size = Size(s * (0.72f + 1.10f * imp), s * 0.26f),
                    style = Stroke(width = s * 0.045f * fade),
                )
            }

            // 4. Blade vs Chi Rift (Steel slicing through Bishop's emerald chi or vice-versa)
            c.attacker.type == PieceType.BISHOP || c.defender.type == PieceType.BISHOP -> {
                val span = s * (0.32f + 0.36f * imp)
                drawLine(JADE_CHI.copy(alpha = 0.72f * fade), Offset(clashCenter.x - span, clashCenter.y + span * 0.42f), Offset(clashCenter.x + span, clashCenter.y - span * 0.42f), strokeWidth = s * 0.060f * fade, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = 0.90f * fade), Offset(clashCenter.x - span, clashCenter.y + span * 0.42f), Offset(clashCenter.x + span, clashCenter.y - span * 0.42f), strokeWidth = s * 0.020f * fade, cap = StrokeCap.Round)
            }
        }
    }

    private fun pieceRankValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT -> 3
        PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 10
    }

    private fun DrawScope.drawDuelFinaleResolve(c: DuelCtx, atkStartX: Float, defStartX: Float) {
        val u = ((c.p - 0.80f) / 0.20f).coerceIn(0f, 1f)
        val fadeOut = (1f - u).coerceIn(0f, 1f)
        val settle = 1f - (1f - u) * (1f - u)
        val s = c.s
        val f = c.facing

        if (fadeOut > 0.03f) {
            val fallPose = when (c.defender.type) {
                PieceType.PAWN -> RoninFighterPose(
                    Offset(defStartX + f * s * 0.12f * u, c.groundY), -f,
                    torsoLean = -0.76f - 0.20f * u, crouch = 0.88f, frontArmAngle = -2.1f, backArmAngle = 1.5f, weaponAngle = -2.5f, sashPhase = 20f + u * 3f,
                )
                PieceType.KNIGHT -> RoninFighterPose(
                    // Kneels with naginata planted upright in courtyard
                    Offset(defStartX + f * s * 0.06f * u, c.groundY), -f,
                    torsoLean = -0.35f - 0.18f * u, crouch = 0.78f, frontArmAngle = -0.8f, backArmAngle = 1.3f, weaponAngle = -1.55f, sashPhase = 20f + u * 4f,
                )
                PieceType.BISHOP -> RoninFighterPose(
                    // Meditative levitating fade with rising emerald chi motes
                    Offset(defStartX + f * s * 0.10f * u, c.groundY - s * 0.14f * u), -f,
                    torsoLean = -0.24f, crouch = 0.35f, frontArmAngle = -0.4f, backArmAngle = 0.8f, weaponAngle = -1.55f, cloakBillow = 1.35f, sashPhase = 20f + u * 5f,
                )
                PieceType.ROOK -> RoninFighterPose(
                    // Heavy armored collapse onto one iron-plated knee
                    Offset(defStartX + f * s * 0.04f * u, c.groundY), -f,
                    torsoLean = 0.32f + 0.16f * u, crouch = 0.92f, frontArmAngle = 0.9f, backArmAngle = 1.2f, weaponAngle = 1.55f, sashPhase = 20f + u * 2f,
                )
                PieceType.QUEEN -> RoninFighterPose(
                    // Sweeping royal cloak spin fade
                    Offset(defStartX + f * s * 0.14f * u, c.groundY - s * 0.06f * u), -f,
                    torsoLean = -0.58f - 0.18f * u, crouch = 0.62f, frontArmAngle = -2.2f, backArmAngle = 2.0f, weaponAngle = -2.6f, offhandWeaponAngle = 2.4f, cloakBillow = 1.6f, sashPhase = 20f + u * 6f,
                )
                PieceType.KING -> RoninFighterPose(
                    // Dignified sovereign kneel planting the great Odachi blade
                    Offset(defStartX + f * s * 0.05f * u, c.groundY), -f,
                    torsoLean = 0.20f + 0.14f * u, crouch = 0.84f, frontArmAngle = 0.75f, backArmAngle = 1.0f, weaponAngle = 1.55f, cloakBillow = 1.45f, sashPhase = 20f + u * 3f,
                )
            }
            drawRoninWarrior(fallPose, c.defender.type, c.defCloth, c.defTrim, c.defSash, s, fadeOut * 0.85f)

            // Signature defeat flourish per defender class
            when (c.defender.type) {
                PieceType.BISHOP -> for (k in 0 until 6) {
                    val mx = defStartX + (k - 2.5f) * s * 0.12f
                    val my = c.groundY - s * (0.20f + 0.55f * u + (k % 3) * 0.12f)
                    drawCircle(JADE_CHI.copy(alpha = 0.75f * fadeOut), s * 0.032f, Offset(mx, my))
                }
                PieceType.ROOK -> drawOval(
                    color = IRON_DARK.copy(alpha = 0.28f * fadeOut),
                    topLeft = Offset(defStartX - s * (0.28f + 0.20f * u), c.groundY - s * 0.08f),
                    size = Size(s * (0.56f + 0.40f * u), s * 0.16f),
                )
                PieceType.KING -> drawCircle(
                    brush = Brush.radialGradient(
                        listOf(c.defTrim.copy(alpha = 0.45f * fadeOut), Color.Transparent),
                        center = Offset(defStartX, c.groundY - s * 0.42f),
                        radius = s * (0.40f + 0.30f * u),
                    ),
                    radius = s * (0.40f + 0.30f * u),
                    center = Offset(defStartX, c.groundY - s * 0.42f),
                )
                else -> Unit
            }
        }

        drawDriftingPetals(
            origin = Offset(c.targetC.x + f * s * 0.22f, c.groundY - s * 0.44f),
            t = 0.55f + u * 0.45f,
            facing = f,
            count = if (c.defender.type == PieceType.QUEEN) 18 else 12,
            squareSize = s,
        )

        val fighterA = (1f - u * 1.25f).coerceIn(0f, 1f)
        val pieceA = (u * 1.18f).coerceIn(0f, 1f)
        val atkRoot = Offset(atkStartX + (c.targetC.x - atkStartX) * settle, c.groundY)
        if (fighterA > 0.02f) {
            drawRoninWarrior(
                RoninFighterPose(atkRoot, f, 0.10f * (1f - settle), 0.20f * (1f - settle), 0.55f, 1.0f, 1.05f, sashPhase = 22f + u * 2f),
                c.attacker.type, c.atkCloth, c.atkTrim, c.atkSash, s, fighterA,
            )
        }
        if (pieceA > 0.02f) {
            drawPiece(c.attacker, c.set, c.toTl, s, alpha = pieceA, rotationDeg = c.atkRot)
        }
    }
}
