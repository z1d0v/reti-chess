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
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.ui.board.RoninFighterRenderer.AIKIDO_CYAN
import com.reti.app.ui.board.RoninFighterRenderer.CRIMSON_SILK
import com.reti.app.ui.board.RoninFighterRenderer.GOLD_IMPERIAL
import com.reti.app.ui.board.RoninFighterRenderer.GOLD_LIGHT
import com.reti.app.ui.board.RoninFighterRenderer.INK_SUMI
import com.reti.app.ui.board.RoninFighterRenderer.INK_WASH
import com.reti.app.ui.board.RoninFighterRenderer.JADE_CHI
import com.reti.app.ui.board.RoninFighterRenderer.JADE_SILK
import com.reti.app.ui.board.RoninFighterRenderer.PAPER_MIST
import com.reti.app.ui.board.RoninFighterRenderer.PAPER_WARM
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_AMBER
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_HOT
import com.reti.app.ui.board.RoninFighterRenderer.STEEL_BRIGHT
import com.reti.app.ui.board.RoninFighterRenderer.drawAikidoKiSpiral
import com.reti.app.ui.board.RoninFighterRenderer.drawBallisticSparks
import com.reti.app.ui.board.RoninFighterRenderer.drawChiMandalaShield
import com.reti.app.ui.board.RoninFighterRenderer.drawCrimsonLotusSupernova
import com.reti.app.ui.board.RoninFighterRenderer.drawCurvedBladeRibbon
import com.reti.app.ui.board.RoninFighterRenderer.drawDriftingPetals
import com.reti.app.ui.board.RoninFighterRenderer.drawGroundFractureAndDebris
import com.reti.app.ui.board.RoninFighterRenderer.drawImpactBurst
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaArchetype
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaScreentoneEdge
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaSpeedLines
import com.reti.app.ui.board.RoninFighterRenderer.drawOfudaTalisman
import com.reti.app.ui.board.RoninFighterRenderer.drawOnmyojiSpiritPillar
import com.reti.app.ui.board.RoninFighterRenderer.drawSpearVortexCone
import com.reti.app.ui.board.RoninFighterRenderer.drawSteelGlint
import com.reti.app.ui.board.RoninFighterRenderer.drawSumiGoldenDragon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-width cinematic ~1,850 ms **Feudal Japanese Manga Clash Cut-In** for **Ronin**.
 *
 * Every winning piece plays its own **completely distinct animation structure, camera rhythm,
 * and Feudal Japanese warrior silhouette** (zero repeated 3-stroke slash template!):
 * - [PieceType.PAWN]:   **Unarmed *Aikidō* Tenkan Pivot & *Ukemi* Roll (合気):** Opponent lunges in first;
 *   serene upright martial artist steps off-line in a 180° *tenkan* pivot, redirects their momentum smoothly
 *   along a circular *Ki* stream, and lets them glide away in an effortless forward *ukemi* breakfall roll!
 * - [PieceType.KNIGHT]: **Mounted Armored Cavalry *Yari* Charge (騎馬):** Full galloping armored warhorse
 *   & horned samurai lancer bursts in from off-screen with a drilling wind-cone horizontal spear impale & heroic rear-up!
 * - [PieceType.BISHOP]: **Levitating *Onmyōji* Spellcraft (陰陽):** Floating tall-hatted shrine sorcerer
 *   fires 6 glowing *ofuda* paper talismans locking a spinning *Seiman* star trap, then calls down a sky-to-earth spirit pillar!
 * - [PieceType.ROOK]:   **Colossal Siege Titan Meteor Crush (城塞):** Hulking 1.45× *Ō-yoroi* giant stomps
 *   unflinchingly through sparks, leaps skyward & drops a massive spiked *kanabō* straight down into an earthquake crater!
 * - [PieceType.QUEEN]:  ***Onna-Bugeisha* Moonlit Crimson Lotus Dance (紅蓮桜舞):** Panel shifts to a
 *   velvet moonlit twilight sky; Empress vaults in a continuous acrobatic spiral over & around the
 *   defender weaving intertwining *ukiyo-e* crimson & gold silk-blade loops, pauses in a Moonlit Eclipse
 *   Impact Frame, lands behind them sheathing both blades & blooms an 8-petal Crimson Lotus supernova!
 * - [PieceType.KING]:   **Supreme Shogun Sky-Dragon Horizon Split (将軍):** Storm gathers around the towering
 *   caped Shogun & coiling Golden Sky Dragon, ending in ONE single horizontal cleave that physically shifts the split panel!
 */
object RoninDuelOverlay {

    private data class MangaCtx(
        val p: Float,
        val panelTop: Float,
        val panelW: Float,
        val panelH: Float,
        val centerX: Float,
        val groundY: Float,
        val unitH: Float,
        val facing: Float,
        val attacker: Piece,
        val defender: Piece,
        val atkCloth: Color,
        val atkShadow: Color,
        val atkTrim: Color,
        val atkSash: Color,
        val defCloth: Color,
        val defShadow: Color,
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
        textMeasurer: TextMeasurer? = null,
    ) {
        val p = progress.coerceIn(0f, 1f)
        val boardW = size.width
        val boardH = size.height
        val targetC = Offset(toTopLeft.x + squareSize * 0.5f, toTopLeft.y + squareSize * 0.5f)
        val fromC = Offset(fromTopLeft.x + squareSize * 0.5f, fromTopLeft.y + squareSize * 0.5f)
        val facing = if (toTopLeft.x >= fromTopLeft.x) 1f else -1f

        // BOARD LAYER: Pre-panel lock-on dash & post-panel victorious settle
        if (p < 0.18f) {
            val u = (p / 0.18f).coerceIn(0f, 1f)
            val ease = 1f - (1f - u) * (1f - u)
            val pieceFade = (1f - (u - 0.52f).coerceAtLeast(0f) / 0.48f).coerceIn(0f, 1f)
            val cur = Offset(
                fromTopLeft.x + (toTopLeft.x - fromTopLeft.x) * (ease * 0.65f),
                fromTopLeft.y + (toTopLeft.y - fromTopLeft.y) * (ease * 0.65f),
            )
            drawLine(INK_SUMI.copy(alpha = 0.72f * (1f - u * 0.4f)), fromC, Offset(cur.x + squareSize * 0.5f, cur.y + squareSize * 0.5f), squareSize * 0.14f, StrokeCap.Round)
            drawLine(GOLD_IMPERIAL.copy(alpha = 0.85f * (1f - u * 0.3f)), fromC, Offset(cur.x + squareSize * 0.5f, cur.y + squareSize * 0.5f), squareSize * 0.045f, StrokeCap.Round)
            drawCircle(CRIMSON_SILK.copy(alpha = 0.85f * pieceFade), squareSize * (0.52f + 0.32f * (1f - ease)), targetC, style = Stroke(squareSize * 0.055f))
            drawPiece(defender, set, toTopLeft, squareSize, alpha = pieceFade, rotationDeg = defenderRotationBase)
            drawPiece(attacker, set, cur, squareSize, alpha = pieceFade, rotationDeg = attackerRotationBase, scale = 1f + 0.12f * ease)
        } else if (p > 0.85f) {
            val u = ((p - 0.85f) / 0.15f).coerceIn(0f, 1f)
            val settle = 1f - (1f - u) * (1f - u)
            drawPiece(attacker, set, Offset(toTopLeft.x, toTopLeft.y - (1f - settle) * squareSize * 0.16f), squareSize, alpha = settle, rotationDeg = attackerRotationBase, scale = 1f + 0.14f * (1f - settle))
            drawDriftingPetals(targetC, u, facing, 12, squareSize * 1.3f)
        }

        if (p !in 0.08f..0.93f) return

        val openT = ((p - 0.08f) / 0.09f).coerceIn(0f, 1f)
        val closeT = ((0.93f - p) / 0.09f).coerceIn(0f, 1f)
        val panelEnv = minOf(1f - (1f - openT) * (1f - openT) * (1f - openT), closeT * closeT * (3f - 2f * closeT)).coerceIn(0f, 1f)

        drawRect(Color(0xFF0C100E).copy(alpha = 0.54f * panelEnv), Offset.Zero, Size(boardW, boardH))

        val fullPanelH = boardH * 0.57f
        val curH = fullPanelH * panelEnv
        val centerY = boardH * 0.50f
        val topY = centerY - curH * 0.5f
        val botY = centerY + curH * 0.5f
        val slant = boardH * 0.022f * panelEnv

        val panelClip = Path().apply {
            moveTo(-4f, topY + slant)
            lineTo(boardW + 4f, topY - slant)
            lineTo(boardW + 4f, botY - slant)
            lineTo(-4f, botY + slant)
            close()
        }

        // Camera shake tailored to each archetype's unique impact beat!
        val shake = computeArchetypeShake(attacker.type, p, boardW)

        val ctx = MangaCtx(
            p = p,
            panelTop = centerY - fullPanelH * 0.5f,
            panelW = boardW,
            panelH = fullPanelH,
            centerX = boardW * 0.5f + shake.x,
            groundY = centerY + fullPanelH * 0.35f + shake.y,
            unitH = fullPanelH * 0.66f,
            facing = facing,
            attacker = attacker,
            defender = defender,
            atkCloth = if (attacker.side == Side.WHITE) Color(0xFFF7F1E2) else Color(0xFF1F2631),
            atkShadow = if (attacker.side == Side.WHITE) Color(0xFFD9CDBA) else Color(0xFF12171E),
            atkTrim = if (attacker.side == Side.WHITE) Color(0xFFC99536) else Color(0xFFE0AF4F),
            atkSash = if (attacker.side == Side.WHITE) CRIMSON_SILK else JADE_SILK,
            defCloth = if (defender.side == Side.WHITE) Color(0xFFF7F1E2) else Color(0xFF1F2631),
            defShadow = if (defender.side == Side.WHITE) Color(0xFFD9CDBA) else Color(0xFF12171E),
            defTrim = if (defender.side == Side.WHITE) Color(0xFFC99536) else Color(0xFFE0AF4F),
            defSash = if (defender.side == Side.WHITE) CRIMSON_SILK else JADE_SILK,
        )

        clipPath(panelClip) {
            when (attacker.type) {
                PieceType.PAWN -> drawPawnAikidoThrow(ctx, textMeasurer)
                PieceType.KNIGHT -> drawKnightCavalrySpearCharge(ctx, textMeasurer)
                PieceType.BISHOP -> drawBishopOnmyojiSpellcraft(ctx, textMeasurer)
                PieceType.ROOK -> drawRookFortressMeteorCrush(ctx, textMeasurer)
                PieceType.QUEEN -> drawQueenBlossomTeleportBlitz(ctx, textMeasurer)
                PieceType.KING -> drawKingShogunHorizonSplit(ctx, textMeasurer)
            }
        }

        // Bold calligraphic double-inked manga cut-in borders
        val borderOuter = (boardW * 0.011f).coerceAtLeast(5f)
        val borderInner = (boardW * 0.003f).coerceAtLeast(1.8f)
        drawLine(INK_SUMI, Offset(-4f, topY + slant), Offset(boardW + 4f, topY - slant), strokeWidth = borderOuter)
        drawLine(INK_SUMI, Offset(-4f, botY + slant), Offset(boardW + 4f, botY - slant), strokeWidth = borderOuter)
        val accentEdge = when (attacker.type) {
            PieceType.PAWN -> AIKIDO_CYAN
            PieceType.BISHOP -> JADE_CHI
            PieceType.ROOK -> SPARK_AMBER
            else -> GOLD_IMPERIAL
        }.copy(alpha = 0.85f * panelEnv)
        drawLine(accentEdge, Offset(0f, topY + slant + borderOuter * 0.72f), Offset(boardW, topY - slant + borderOuter * 0.72f), strokeWidth = borderInner)
        drawLine(accentEdge, Offset(0f, botY + slant - borderOuter * 0.72f), Offset(boardW, botY - slant - borderOuter * 0.72f), strokeWidth = borderInner)
    }

    // =========================================================================
    // 1. PAWN WINS — AUTHENTIC AIKIDŌ TENKAN PIVOT, KI REDIRECTION & UKEMI ROLL!
    // =========================================================================

    private fun DrawScope.drawPawnAikidoThrow(c: MangaCtx, tm: TextMeasurer?) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val p = c.p

        // Calm, sunlit wooden dojo backdrop (serene flowing water-wind mood — zero brute force!)
        drawCourtyardBackdrop(c, tm, skyTop = Color(0xFFF7F2E6), skyBot = Color(0xFFE3DAC6), speedAlpha = if (p in 0.36f..0.70f) 0.16f else 0.06f, moonTint = AIKIDO_CYAN)

        when {
            p < 0.32f -> {
                // Beat A — AWASE (Blending): Opponent rushes aggressively straight at the serene Aikidōka,
                // who stands upright & relaxed with open guiding tegatana (sword-hand) palm!
                val u = ((p - 0.08f) / 0.24f).coerceIn(0f, 1f)
                val atkX = c.centerX - f * w * 0.16f
                val defX = c.centerX + f * w * (0.34f - 0.32f * u * u)
                drawGroundShadow(atkX, c.groundY, h * 0.26f)
                drawGroundShadow(defX, c.groundY, h * 0.34f)

                drawMangaArchetype(
                    RoninFighterPose(Offset(defX, c.groundY), -f, torsoLean = 0.40f * u, crouch = 0.32f, frontArmAngle = -0.25f, backArmAngle = 1.25f, weaponAngle = -0.18f, gallopPhase = u * 12f, hoverHeight = 0.55f, sashPhase = u * 9f, expressionIntensity = 0.90f),
                    c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, 1f,
                )
                // Upright, calm, unstrained Aikidō hanmi stance — zero crouch/brace!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.06f, crouch = 0.18f, frontArmAngle = -0.18f, backArmAngle = 0.75f, weaponAngle = -0.12f, sashPhase = u * 5f, expressionIntensity = 0.85f),
                    PieceType.PAWN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
            }

            p < 0.64f -> {
                // Beat B — TENKAN (180° Off-Line Pivot & Circular Ki Redirection — NO overhead Judo lift!):
                // The Aikidōka steps smoothly aside off the attack line and guides the opponent's OWN
                // momentum cleanly past in a sweeping circular horizontal flow!
                val u = ((p - 0.32f) / 0.32f).coerceIn(0f, 1f)
                val flow = u * u * (3f - 2f * u)
                // Aikidōka glides gracefully slightly to the rear-side & pivots facing the opponent's path!
                val atkX = c.centerX - f * w * (0.16f - 0.22f * flow)
                val atkFacing = if (flow < 0.45f) f else -f

                // Opponent's own momentum carries them smoothly PAST the Aikidōka along a low circular sweep
                // (never hoisted over the shoulder — tilted off-balance forward into a sweeping spiral!)
                val defX = c.centerX + f * w * (0.02f - 0.34f * flow)
                val defArcY = -sin(flow * PI).toFloat() * h * 0.16f
                val defTilt = -f * (52f * flow + 38f * flow * flow) // tipped off-balance forward along their rush!

                drawGroundShadow(atkX, c.groundY, h * 0.26f)
                drawGroundShadow(defX, c.groundY, h * 0.30f)

                // Luminous horizontal Aikidō Ki-flow circular ribbons wrapping cleanly around the tenkan pivot!
                val pivotC = Offset(c.centerX - f * w * 0.04f, c.groundY - h * 0.44f)
                drawAikidoKiSpiral(pivotC, h * (0.44f + 0.16f * sin(u * PI).toFloat()), u * 4.5f, alpha = 0.90f)
                // Twin serene calligraphic wind-stream ribbons tracing the redirected horizontal momentum
                val stream = Path().apply {
                    moveTo(c.centerX + f * w * 0.28f, c.groundY - h * 0.46f)
                    cubicTo(
                        c.centerX + f * w * 0.04f, c.groundY - h * 0.70f,
                        c.centerX - f * w * 0.14f, c.groundY - h * 0.62f,
                        defX - f * h * 0.18f, c.groundY - h * 0.24f,
                    )
                }
                drawPath(stream, AIKIDO_CYAN.copy(alpha = 0.62f * sin(u * PI).toFloat()), style = Stroke(h * 0.068f, cap = StrokeCap.Round))
                drawPath(stream, STEEL_BRIGHT.copy(alpha = 0.90f * sin(u * PI).toFloat()), style = Stroke(h * 0.024f, cap = StrokeCap.Round))

                // Off-balance opponent swept cleanly past by their own force!
                drawMangaArchetype(
                    RoninFighterPose(Offset(defX, c.groundY + defArcY), -f, torsoLean = 0.55f, crouch = 0.32f, bodyRollDeg = defTilt, sashPhase = 8f + u * 14f, expressionIntensity = 0.25f),
                    c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, 1f,
                )
                // Serene Aikidōka upright throughout the tenkan pivot, guiding effortlessly with downward tegatana palm!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), atkFacing, torsoLean = 0.10f, crouch = 0.22f, frontArmAngle = -0.35f + 0.95f * flow, backArmAngle = 1.15f, weaponAngle = -0.20f + 0.85f * flow, sashPhase = 6f + u * 9f, expressionIntensity = 0.95f),
                    PieceType.PAWN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
            }

            else -> {
                // Beat C — UKEMI & ZANSHIN: Effortless forward breakfall tuck-roll gliding away along the tatami
                // while calm water-ripple Ki rings spread gently beneath the upright Aikidōka! (Zero crater!)
                val u = ((p - 0.64f) / 0.29f).coerceIn(0f, 1f)
                val fade = (1f - u).coerceIn(0f, 1f)
                val atkX = c.centerX + f * w * 0.08f
                val rollX = c.centerX - f * w * (0.32f + 0.24f * u)
                val ukemiHop = -abs(sin(u * PI)).toFloat() * h * 0.14f * fade

                drawGroundShadow(atkX, c.groundY, h * 0.26f)

                // Serene expanding water-surface Ki ripples across the wooden dojo floor (harmonious, NOT destructive!)
                val matContact = Offset(c.centerX - f * w * 0.28f, c.groundY)
                for (ring in 0..2) {
                    val rr = h * (0.20f + (0.85f - ring * 0.20f) * u)
                    drawOval(
                        color = (if (ring == 1) STEEL_BRIGHT else AIKIDO_CYAN).copy(alpha = (0.78f - ring * 0.14f) * fade),
                        topLeft = Offset(matContact.x - rr, matContact.y - rr * 0.20f),
                        size = Size(rr * 2f, rr * 0.40f),
                        style = Stroke(h * (0.032f - ring * 0.006f) * fade),
                    )
                }

                // Opponent executing a clean forward Aikidō ukemi breakfall roll smoothly off the mat!
                drawMangaArchetype(
                    RoninFighterPose(Offset(rollX, c.groundY + ukemiHop - h * 0.04f), -f, crouch = 0.65f, bodyRollDeg = -f * (90f + 270f * u), sashPhase = 16f + u * 10f, expressionIntensity = 0.10f),
                    c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, (1f - (u - 0.35f).coerceAtLeast(0f) * 1.45f).coerceIn(0.12f, 1f),
                )

                // Upright, calm Aikidōka holding serene Zanshin posture facing the rolled opponent!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), -f, torsoLean = 0.04f, crouch = 0.16f, frontArmAngle = 0.42f, backArmAngle = 1.45f, weaponAngle = 0.48f, sashPhase = 14f + u * 4f, expressionIntensity = 0.85f),
                    PieceType.PAWN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                drawDriftingPetals(Offset(c.centerX, c.groundY - h * 0.42f), u, -f, 14, h * 1.15f)
            }
        }
    }

    // =========================================================================
    // 2. KNIGHT WINS — FULL MOUNTED ARMORED CAVALRY SPEAR CHARGE & REAR-UP!
    // =========================================================================

    private fun DrawScope.drawKnightCavalrySpearCharge(c: MangaCtx, tm: TextMeasurer?) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val p = c.p

        // Screaming HORIZONTAL cavalry speed-lines across the sunlit battlefield!
        val isImpact = p in 0.54f..0.60f
        if (isImpact) {
            drawRect(Color(0xFFFFFDF7), Offset(0f, c.panelTop - 24f), Size(w, c.panelH + 48f))
            drawMangaSpeedLines(Offset(c.centerX, c.groundY - h * 0.5f), 0f, c.panelTop, w, c.panelH, 52, 0f, INK_SUMI, 0.92f, seed = 211, horizontalOnly = true)
            val atkX = c.centerX - f * w * 0.04f
            val defX = c.centerX + f * w * 0.24f
            drawMangaArchetype(RoninFighterPose(Offset(defX, c.groundY), -f, torsoLean = -0.55f, crouch = 0.45f, silhouetteOnly = true), c.defender.type, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f)
            drawMangaArchetype(RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.32f, frontArmAngle = 0.0f, weaponAngle = 0.0f, gallopPhase = 18f, silhouetteOnly = true), PieceType.KNIGHT, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f)
            // Piercing horizontal lance-beam flash (NOT a diagonal sword slash!)
            val sy = c.groundY - h * 0.56f
            drawLine(CRIMSON_SILK, Offset(atkX, sy), Offset(w * (if (f > 0) 1f else 0f), sy), strokeWidth = h * 0.16f, cap = StrokeCap.Round)
            drawLine(Color.White, Offset(atkX, sy), Offset(w * (if (f > 0) 1f else 0f), sy), strokeWidth = h * 0.06f, cap = StrokeCap.Round)
            return
        }

        drawCourtyardBackdrop(c, tm, skyTop = PAPER_WARM, skyBot = Color(0xFFD5DACC), speedAlpha = 0.34f, horizontalSpeed = true)

        when {
            p < 0.54f -> {
                // Beat A: ARMORED WARHORSE BURSTS IN FROM FAR OFF-SCREEN AT BLISTERING GALLOP!
                val u = ((p - 0.08f) / 0.46f).coerceIn(0f, 1f)
                val charge = u * u * (2.4f - 1.4f * u).coerceIn(0f, 1.05f)
                val atkX = c.centerX - f * w * (0.68f - 0.64f * charge)
                val defX = c.centerX + f * w * 0.25f
                drawGroundShadow(atkX, c.groundY, h * 0.46f)
                drawGroundShadow(defX, c.groundY, h * 0.30f)

                // Defender bracing nervously on the right (Bishop floats magic shield, Rook plants armor, etc.)
                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), u * 8f, threat = u)

                // Galloping armored Warhorse + Horned Lancer couching horizontal Yari spear!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.32f, frontArmAngle = 0.02f, weaponAngle = 0.02f, gallopPhase = u * 22f, sashPhase = u * 16f, expressionIntensity = 1f),
                    PieceType.KNIGHT, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                // Drilling spiral wind-cone wrapping the charging Yari spear tip!
                val spearTip = Offset(atkX + f * h * 1.18f, c.groundY - h * 0.58f)
                drawSpearVortexCone(spearTip, f, length = h * 0.72f, radius = h * 0.24f, phase = u * 10f, accent = c.atkSash, alpha = (u * 1.4f).coerceIn(0f, 0.95f))

                // Kicking hoof dust clods billowing behind the galloping steed!
                for (k in 0 until 5) {
                    val dx = atkX - f * h * (0.34f + k * 0.14f)
                    val dy = c.groundY - h * (0.04f + (k % 3) * 0.05f)
                    drawCircle(Color(0xFFD5CCB8).copy(alpha = 0.58f * u), h * (0.045f + k * 0.015f), Offset(dx, dy))
                }
            }

            else -> {
                // Beat B: SUPERSONIC PIERCE SHOCK-CONE & HEROIC WARHORSE REAR-UP!
                val u = ((p - 0.60f) / 0.33f).coerceIn(0f, 1f)
                val fade = (1f - u).coerceIn(0f, 1f)
                val rear = sin((u * 1.35f).coerceAtMost(1f) * PI * 0.65).toFloat()
                val atkX = c.centerX - f * w * 0.06f
                val defX = c.centerX + f * w * (0.28f + 0.24f * u)
                drawGroundShadow(atkX, c.groundY, h * 0.42f)

                // Defender blasted far back horizontally by the lance impact!
                drawMangaArchetype(
                    RoninFighterPose(Offset(defX, c.groundY - sin(u * PI).toFloat() * h * 0.18f), -f, torsoLean = -0.68f, crouch = 0.55f, bodyRollDeg = f * 22f * u, sashPhase = 14f + u * 8f, expressionIntensity = 0.15f),
                    c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, fade.coerceIn(0.15f, 1f),
                )
                // Armored warhorse rearing heroically high on its hind hooves!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = -0.10f, frontArmAngle = -0.75f * rear, weaponAngle = -0.95f * rear, horseRear = rear, sashPhase = 16f + u * 10f, expressionIntensity = 1f),
                    PieceType.KNIGHT, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                // Piercing forward shock-cone rings bursting cleanly behind the defender!
                val pierceC = Offset(c.centerX + f * w * 0.20f, c.groundY - h * 0.56f)
                for (ring in 0..2) {
                    val rx = pierceC.x + f * h * (0.12f + ring * 0.20f) * u
                    val rr = h * (0.18f + (0.52f - ring * 0.10f) * u)
                    drawOval((if (ring == 0) c.atkSash else GOLD_LIGHT).copy(alpha = 0.85f * fade), Offset(rx - rr * 0.28f, pierceC.y - rr), Size(rr * 0.56f, rr * 2f), style = Stroke(h * 0.042f * fade))
                }
                drawBallisticSparks(pierceC, u, 44, h * 1.1f, seed = 239, accentTint = c.atkSash)
            }
        }
    }

    // =========================================================================
    // 3. BISHOP WINS — LEVITATING ONMYŌJI TALISMAN SEAL & HEAVENLY SPIRIT PILLAR!
    // =========================================================================

    private fun DrawScope.drawBishopOnmyojiSpellcraft(c: MangaCtx, tm: TextMeasurer?) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val p = c.p

        // Ethereal misty twilight-emerald shrine mood (pure Japanese occult spellcraft!)
        drawCourtyardBackdrop(c, tm, skyTop = Color(0xFFE5EFE8), skyBot = Color(0xFFBBD3C4), speedAlpha = if (p in 0.54f..0.82f) 0.28f else 0.08f, moonTint = JADE_CHI)

        val atkX = c.centerX - f * w * 0.27f
        val defX = c.centerX + f * w * 0.24f
        val sealCenter = Offset(defX, c.groundY - h * 0.44f)

        when {
            p < 0.50f -> {
                // Beat A: Levitating Onmyōji floats high & launches 6 glowing Ofuda talismans to cage defender!
                val u = ((p - 0.08f) / 0.42f).coerceIn(0f, 1f)
                val flight = ((u - 0.22f) / 0.78f).coerceIn(0f, 1f)
                drawGroundShadow(defX, c.groundY, h * 0.32f)

                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), u * 9f, threat = u)

                // Levitating Onmyōji rising higher with both crane-wing sleeves spread wide!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = -0.05f, frontArmAngle = -0.55f - 0.45f * u, backArmAngle = 2.6f, hoverHeight = 0.35f + 0.65f * u, sashPhase = u * 9f, expressionIntensity = 0.95f),
                    PieceType.BISHOP, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )

                // 6 Glowing Ofuda Paper Talismans streaking across the sky & locking in a circle around defender!
                if (flight > 0f) {
                    val ease = 1f - (1f - flight) * (1f - flight)
                    for (k in 0 until 6) {
                        val a = k * (2f * PI.toFloat() / 6f) + flight * 2.2f
                        val destX = sealCenter.x + cos(a) * h * 0.44f
                        val destY = sealCenter.y + sin(a) * h * 0.36f
                        val startX = atkX + f * h * 0.24f
                        val startY = c.groundY - h * 0.72f
                        val tx = startX + (destX - startX) * ease
                        val ty = startY + (destY - startY) * ease - sin(ease * PI).toFloat() * h * 0.18f
                        drawLine(JADE_CHI.copy(alpha = 0.45f * (1f - ease * 0.4f)), Offset(startX, startY), Offset(tx, ty), strokeWidth = h * 0.016f)
                        drawOfudaTalisman(Offset(tx, ty), h * 0.11f, rotDeg = (a * 180f / PI.toFloat()) + 90f, alpha = 1f)
                    }
                    // Spinning Seiman sacred magic circle locking around defender!
                    if (flight > 0.45f) {
                        val sa = ((flight - 0.45f) / 0.55f).coerceIn(0f, 1f)
                        drawChiMandalaShield(sealCenter, h * (0.48f * sa), flight * 6f, crackProgress = 0f, alpha = sa)
                    }
                }
            }

            else -> {
                // Beat B: HEAVENLY EMERALD SPIRIT-LIGHTNING PILLAR BLASTS SKY-TO-EARTH!!
                val u = ((p - 0.50f) / 0.43f).coerceIn(0f, 1f)
                val beamEnv = sin((u * 1.15f).coerceAtMost(1f) * PI).toFloat().coerceIn(0f, 1f)
                val fade = (1f - u).coerceIn(0f, 1f)

                // Defender lifted off the ground & dissolved in incandescent emerald spirit light!
                if (fade > 0.05f) {
                    drawMangaArchetype(
                        RoninFighterPose(Offset(defX, c.groundY - h * 0.28f * u), -f, torsoLean = -0.35f, crouch = 0.2f, sashPhase = 12f + u * 16f, silhouetteOnly = u < 0.18f),
                        c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, fade,
                    )
                }

                // COLOSSAL VERTICAL SKY-TO-EARTH SPIRIT PILLAR!
                drawOnmyojiSpiritPillar(
                    centerX = defX,
                    panelTop = c.panelTop,
                    groundY = c.groundY,
                    beamWidth = h * (0.46f + 0.28f * beamEnv),
                    u = u,
                    alpha = (beamEnv * 1.15f).coerceIn(0f, 1f),
                )

                // Serene hovering Onmyōji closing golden war-fan cleanly!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.04f, frontArmAngle = -0.25f, backArmAngle = 2.2f, hoverHeight = 0.95f - 0.25f * u, sashPhase = 9f + u * 8f, expressionIntensity = 1f),
                    PieceType.BISHOP, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )

                // Rising emerald spirit motes & fluttering burned talisman slips!
                for (k in 0 until 8) {
                    val mx = defX + cos(k * 1.9f + u * 5f) * h * (0.28f + 0.35f * u)
                    val my = c.groundY - h * (0.12f + ((u * 1.3f + k * 0.11f) % 1f) * 1.05f)
                    drawCircle(if (k % 2 == 0) JADE_CHI.copy(alpha = fade) else GOLD_LIGHT.copy(alpha = fade), h * 0.032f, Offset(mx, my))
                }
                drawBallisticSparks(sealCenter, u, 36, h * 1.05f, seed = 337, accentTint = JADE_CHI)
            }
        }
    }

    // =========================================================================
    // 4. ROOK WINS — UNSTOPPABLE HEAVY SIEGE MARCH & VERTICAL METEOR KANABŌ CRUSH!
    // =========================================================================

    private fun DrawScope.drawRookFortressMeteorCrush(c: MangaCtx, tm: TextMeasurer?) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val p = c.p

        val isImpact = p in 0.56f..0.62f
        if (isImpact) {
            // Vertical seismic B&W Impact Frame (crushing STRAIGHT DOWN!)
            drawRect(Color(0xFFFFFDF7), Offset(0f, c.panelTop - 24f), Size(w, c.panelH + 48f))
            drawMangaSpeedLines(Offset(c.centerX + f * w * 0.14f, c.groundY - h * 0.15f), 0f, c.panelTop, w, c.panelH, 58, h * 0.28f, INK_SUMI, 0.94f, seed = 401)
            val atkX = c.centerX - f * w * 0.04f
            val defX = c.centerX + f * w * 0.24f
            drawMangaArchetype(RoninFighterPose(Offset(defX, c.groundY), -f, crouch = 0.72f, silhouetteOnly = true), c.defender.type, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f)
            drawMangaArchetype(RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.44f, crouch = 0.58f, frontArmAngle = 0.75f, weaponAngle = 0.92f, silhouetteOnly = true), PieceType.ROOK, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f)
            // Massive vertical lightning-fissure shock column from top straight into courtyard floor!
            val cx = c.centerX + f * w * 0.15f
            drawLine(SPARK_AMBER, Offset(cx, c.panelTop), Offset(cx, c.groundY), strokeWidth = h * 0.24f)
            drawLine(Color.White, Offset(cx, c.panelTop), Offset(cx, c.groundY), strokeWidth = h * 0.08f)
            return
        }

        drawCourtyardBackdrop(c, tm, skyTop = Color(0xFFF2ECE0), skyBot = Color(0xFFCBC9C0), speedAlpha = if (p > 0.42f) 0.30f else 0.10f, moonTint = SPARK_AMBER)

        when {
            p < 0.42f -> {
                // Beat A: TWO HEAVY GROUND-SHAKING STOMPS — shrugging defender's desperate sparks off iron armor!
                val u = ((p - 0.08f) / 0.34f).coerceIn(0f, 1f)
                val stomp = abs(sin(u * PI * 2.0)).toFloat()
                val atkX = c.centerX - f * w * (0.34f - 0.22f * u)
                val defX = c.centerX + f * w * 0.24f
                drawGroundShadow(atkX, c.groundY, h * 0.44f)
                drawGroundShadow(defX, c.groundY, h * 0.30f)

                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), u * 10f, threat = u)
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY - stomp * h * 0.07f), f, torsoLean = 0.16f, crouch = 0.32f + 0.18f * (1f - stomp), frontArmAngle = -1.65f, weaponAngle = -2.35f, sashPhase = u * 5f, expressionIntensity = 0.9f),
                    PieceType.ROOK, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                // Harmless orange sparks bouncing right off the Titan's heavy iron chestplate!
                if (u > 0.42f) {
                    drawBallisticSparks(Offset(atkX + f * h * 0.22f, c.groundY - h * 0.56f), (u - 0.42f) / 0.58f, 18, h * 0.65f, seed = 433, accentTint = SPARK_AMBER)
                }
            }

            p < 0.56f -> {
                // Beat B: COLOSSAL SKY-LEAP WIND-UP raising the spiked Kanabō overhead!
                val u = ((p - 0.42f) / 0.14f).coerceIn(0f, 1f)
                val rise = sin(u * PI * 0.85).toFloat()
                val atkX = c.centerX - f * w * (0.12f - 0.08f * u)
                val defX = c.centerX + f * w * 0.24f
                drawGroundShadow(atkX, c.groundY, h * (0.44f - 0.14f * rise))
                drawGroundShadow(defX, c.groundY, h * 0.30f)

                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), 10f + u * 6f, threat = 1f)
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY - rise * h * 0.44f), f, torsoLean = -0.18f + 0.58f * u, crouch = 0.25f, frontArmAngle = -2.25f + 2.85f * u, weaponAngle = -2.65f + 3.45f * u, sashPhase = 8f + u * 6f, expressionIntensity = 1f),
                    PieceType.ROOK, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
            }

            else -> {
                // Beat C: EARTHQUAKE CRATER + VERTICAL FOUNTAIN OF 18 ANGULAR MANGA BOULDERS!
                val u = ((p - 0.62f) / 0.31f).coerceIn(0f, 1f)
                val fade = (1f - u).coerceIn(0f, 1f)
                val atkX = c.centerX - f * w * 0.04f
                val craterX = c.centerX + f * w * 0.15f
                val defX = c.centerX + f * w * (0.26f + 0.18f * u)

                drawGroundFractureAndDebris(Offset(craterX, c.groundY), u, h * 1.32f)
                drawImpactBurst(Offset(craterX, c.groundY - h * 0.14f), u, SPARK_AMBER, h * 1.15f, ringScale = 0.95f)
                // Defender launched skyward & tumbling out from the seismic shockwave!
                drawMangaArchetype(
                    RoninFighterPose(Offset(defX, c.groundY - sin(u * PI).toFloat() * h * 0.42f), -f, torsoLean = -0.65f, bodyRollDeg = f * 75f * u, sashPhase = 14f, expressionIntensity = 0.15f),
                    c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, fade.coerceIn(0.16f, 1f),
                )
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.42f, crouch = 0.56f, frontArmAngle = 0.72f, weaponAngle = 0.92f, sashPhase = 14f + u * 4f, expressionIntensity = 0.95f),
                    PieceType.ROOK, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                drawBallisticSparks(Offset(craterX, c.groundY - h * 0.18f), u, 48, h * 1.2f, seed = 491, accentTint = SPARK_AMBER)
            }
        }
    }

    // =========================================================================
    // 5. QUEEN WINS — MOONLIT CRIMSON LOTUS RIBBON-DANCE (紅蓮桜舞 · Guren Ōbu!)
    // =========================================================================

    private fun DrawScope.drawQueenBlossomTeleportBlitz(c: MangaCtx, tm: TextMeasurer?) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val p = c.p
        val top = c.panelTop
        val defX = c.centerX + f * w * 0.06f
        val defC = Offset(defX, c.groundY - h * 0.48f)
        val moonC = Offset(c.centerX, top + c.panelH * 0.44f)
        val moonR = c.panelH * 0.40f

        // ACT 3: MOONLIT ECLIPSE IMPACT FRAME (`0.56..0.63`) — Velvet Black Sky + Giant Ivory Full Moon
        // + Twin Curved Crimson Crescent Blades slicing cleanly across the moon!!
        if (p in 0.56f..0.63f) {
            val u = (p - 0.56f) / 0.07f
            drawRect(Color(0xFF0E0B12), Offset(0f, top - 24f), Size(w, c.panelH + 48f))
            drawCircle(Color(0xFFFFF8EA), moonR * 1.12f, moonC)
            drawMangaSpeedLines(defC, 0f, top, w, c.panelH, 54, h * 0.32f, Color(0xFFFFF4E0), 0.38f, seed = 599)
            drawMangaArchetype(
                RoninFighterPose(Offset(defX, c.groundY), -f, torsoLean = -0.35f, crouch = 0.46f, silhouetteOnly = true),
                c.defender.type, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f,
            )
            // Empress silhouetted gracefully descending behind defender with BOTH katanas swept wide!
            drawMangaArchetype(
                RoninFighterPose(Offset(c.centerX + f * w * 0.30f, c.groundY - h * 0.14f), -f, torsoLean = 0.28f, frontArmAngle = -0.35f, backArmAngle = 2.65f, weaponAngle = -0.55f, offhandWeaponAngle = 2.95f, cloakBillow = 1.9f, silhouetteOnly = true),
                PieceType.QUEEN, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f,
            )
            // Twin sweeping CURVED ukiyo-e crimson crescent slashes crossing right across the moon!
            drawCurvedBladeRibbon(defC, h * 0.88f, -2.55f, 2.45f * (0.6f + 0.4f * u), CRIMSON_SILK, Color.White, 0.98f, h * 0.145f)
            drawCurvedBladeRibbon(defC, h * 0.78f, 0.55f, -2.35f * (0.6f + 0.4f * u), GOLD_IMPERIAL, Color.White, 0.95f, h * 0.125f)
            return
        }

        // Exclusive Moonlit Twilight Crimson-Blossom Backdrop (unlike any other Ronin archetype!)
        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF1F1624), Color(0xFF472133), Color(0xFFD69BA4)), startY = top, endY = top + c.panelH),
            Offset(0f, top - 24f),
            Size(w, c.panelH + 48f),
        )
        // Colossal glowing pale-gold full moon illuminating the night dojo!
        drawCircle(
            Brush.radialGradient(listOf(Color(0xFFFFF5DC).copy(alpha = 0.45f), CRIMSON_SILK.copy(alpha = 0.18f), Color.Transparent), center = moonC, radius = moonR * 1.85f),
            moonR * 1.85f,
            moonC,
        )
        drawCircle(Color(0xFFFFF4DA).copy(alpha = 0.88f), moonR, moonC)
        drawCircle(GOLD_IMPERIAL.copy(alpha = 0.55f), moonR * 1.05f, moonC, style = Stroke(2.4f))

        // Silhouette night temple eaves & dark ink horizon floor
        drawRect(Color(0xFF140F17).copy(alpha = 0.62f), Offset(0f, c.groundY), Size(w, top + c.panelH - c.groundY + 24f))
        drawLine(GOLD_IMPERIAL.copy(alpha = 0.65f), Offset(0f, c.groundY), Offset(w, c.groundY), strokeWidth = 2.6f)
        drawMangaScreentoneEdge(0f, top + c.panelH * 0.03f, w, c.panelH * 0.12f, fromTop = true, color = Color(0xFF0A070D), alpha = 0.24f)
        if (tm != null) drawMatchupStamps(c, tm, lightOnDark = true)

        when {
            p < 0.28f -> {
                // ACT 1 — MOONLIT TWIN-BLADE FLOURISH & RISING PETAL VORTEX!
                val u = ((p - 0.08f) / 0.20f).coerceIn(0f, 1f)
                val atkX = c.centerX - f * w * 0.29f
                drawGroundShadow(atkX, c.groundY, h * 0.30f)
                drawGroundShadow(defX, c.groundY, h * 0.32f)

                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), u * 7f, threat = u * 0.4f)
                // Twin golden-crimson circular flourish ribbons spinning around the Empress's blades!
                val flC = Offset(atkX, c.groundY - h * 0.50f)
                drawCurvedBladeRibbon(flC, h * 0.48f, -1.8f + u * 4.5f, 2.2f, CRIMSON_SILK, GOLD_LIGHT, 0.82f * sin(u * PI).toFloat(), h * 0.075f, addInkSplatters = false)
                drawCurvedBladeRibbon(flC, h * 0.38f, 1.4f - u * 4.2f, -2.0f, GOLD_IMPERIAL, STEEL_BRIGHT, 0.78f * sin(u * PI).toFloat(), h * 0.058f, addInkSplatters = false)
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY - sin(u * PI).toFloat() * h * 0.08f), f, torsoLean = 0.22f, crouch = 0.24f, frontArmAngle = -1.6f + u * 1.4f, backArmAngle = 1.9f - u * 1.2f, weaponAngle = -2.1f + u * 2.2f, offhandWeaponAngle = 2.5f - u * 1.8f, cloakBillow = 1.6f, sashPhase = u * 10f, expressionIntensity = 1f),
                    PieceType.QUEEN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                drawDriftingPetals(flC, u * 0.6f, f, 18, h * 0.95f)
            }

            p < 0.56f -> {
                // ACT 2 — CONTINUOUS AIRBORNE ACROBATIC RIBBON-DANCE ORBITING OVER & AROUND DEFENDER!
                val u = ((p - 0.28f) / 0.28f).coerceIn(0f, 1f)
                val arc = u * u * (3f - 2f * u)
                val startX = c.centerX - f * w * 0.29f
                val endX = c.centerX + f * w * 0.32f
                val queenX = startX + (endX - startX) * arc
                // Fluid double-crest soaring dancer arc sweeping right over the defender across the moon!
                val queenY = c.groundY - sin(arc * PI).toFloat() * h * 0.62f - sin(arc * PI * 2.0).toFloat() * h * 0.12f
                drawGroundShadow(defX, c.groundY, h * 0.32f)

                // Defender whipping around frantically inside the closing silk-and-steel ribbon cage!
                val lookDir = if (arc < 0.52f) -f else f
                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), 8f + u * 14f, threat = 0.5f + 0.5f * u)

                // TWO CONTINUOUS INTERTWINING CALLIGRAPHIC UKIYO-E SILK-AND-STEEL RIBBON HELIXES
                // physically weaving around the defender along the Empress's exact flight curve!
                val segs = 26
                val maxSeg = (segs * arc).toInt().coerceAtLeast(2)
                for (strand in 0..1) {
                    val ribbonPath = Path()
                    for (k in 0..maxSeg) {
                        val t = k.toFloat() / segs
                        val rx = startX + (endX - startX) * t
                        val ry = c.groundY - h * 0.42f - sin(t * PI).toFloat() * h * 0.44f + sin(t * PI * 3.0 + strand * PI).toFloat() * h * 0.26f
                        if (k == 0) ribbonPath.moveTo(rx, ry) else ribbonPath.lineTo(rx, ry)
                    }
                    val col = if (strand == 0) CRIMSON_SILK else GOLD_IMPERIAL
                    drawPath(ribbonPath, INK_SUMI.copy(alpha = 0.72f), style = Stroke(h * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(ribbonPath, col.copy(alpha = 0.92f), style = Stroke(h * 0.072f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(ribbonPath, STEEL_BRIGHT.copy(alpha = 0.96f), style = Stroke(h * 0.024f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }

                // Luminous trailing crescent afterimage silhouette + soaring acrobatic Empress spinning mid-air!
                if (arc > 0.15f) {
                    val gT = (arc - 0.14f).coerceAtLeast(0f)
                    val gx = startX + (endX - startX) * gT
                    val gy = c.groundY - sin(gT * PI).toFloat() * h * 0.62f
                    drawMangaArchetype(
                        RoninFighterPose(Offset(gx, gy), f, torsoLean = 0.42f, bodyRollDeg = f * 360f * gT, frontArmAngle = -0.8f + gT * 3.5f, backArmAngle = 1.6f - gT * 3.2f, weaponAngle = -1.2f + gT * 4.2f, offhandWeaponAngle = 2.0f - gT * 4.0f, cloakBillow = 1.9f, sashPhase = 10f + u * 18f),
                        PieceType.QUEEN, CRIMSON_SILK, INK_WASH, GOLD_LIGHT, CRIMSON_SILK, h * 0.96f, alpha = 0.36f,
                    )
                }
                drawMangaArchetype(
                    RoninFighterPose(Offset(queenX, queenY), f, torsoLean = 0.40f, bodyRollDeg = f * 360f * arc, frontArmAngle = -0.8f + arc * 3.8f, backArmAngle = 1.6f - arc * 3.5f, weaponAngle = -1.2f + arc * 4.6f, offhandWeaponAngle = 2.0f - arc * 4.2f, cloakBillow = 2.0f, sashPhase = 12f + u * 20f, expressionIntensity = 1f),
                    PieceType.QUEEN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )

                // Grazing golden sparks bursting around the encircled defender mid-dance!
                if (arc > 0.32f) {
                    drawBallisticSparks(defC, (arc - 0.32f) / 0.68f, 24, h * 0.85f, seed = 541, accentTint = GOLD_LIGHT)
                }
                drawDriftingPetals(Offset(queenX, queenY - h * 0.45f), u * 0.7f, f, 22, h * 1.05f)
                if (lookDir > 99f) drawCircle(Color.Transparent, 1f, defC)
            }

            else -> {
                // ACT 4 — POISED TOUCHDOWN, TWIN SHEATHE CLICK & 8-PETAL CRIMSON LOTUS SUPERNOVA!!
                val u = ((p - 0.63f) / 0.30f).coerceIn(0f, 1f)
                val bloomU = ((u - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val fade = (1f - bloomU).coerceIn(0f, 1f)
                val atkX = c.centerX + f * w * 0.32f
                drawGroundShadow(atkX, c.groundY, h * 0.30f)

                // Expanding 8-Petal Ukiyo-e Crimson Lotus Supernova blooming right around the defender!
                if (bloomU > 0f) {
                    drawCrimsonLotusSupernova(defC, h * 0.88f, bloomU, alpha = 0.96f)
                    drawCurvedBladeRibbon(defC, h * (0.76f + 0.24f * bloomU), -2.4f + bloomU * 0.6f, 2.6f, CRIMSON_SILK, STEEL_BRIGHT, fade * 0.92f, h * 0.115f)
                    drawCurvedBladeRibbon(defC, h * (0.66f + 0.22f * bloomU), 0.6f - bloomU * 0.6f, -2.5f, GOLD_IMPERIAL, STEEL_BRIGHT, fade * 0.88f, h * 0.095f)
                }

                // Defender collapsing smoothly amidst the blooming crimson petals!
                drawMangaArchetype(
                    RoninFighterPose(Offset(defX - f * w * 0.06f * bloomU, c.groundY), -f, torsoLean = -0.58f * bloomU, crouch = 0.42f + 0.46f * bloomU, sashPhase = 18f, expressionIntensity = 0.15f),
                    c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, (1f - (bloomU - 0.35f).coerceAtLeast(0f) * 1.45f).coerceIn(0.14f, 1f),
                )

                // Poised Onna-Bugeisha Empress standing serenely on the right clicking BOTH katanas home!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), -f, torsoLean = 0.06f, crouch = 0.16f, frontArmAngle = 1.38f, backArmAngle = 1.85f, weaponAngle = 2.42f, offhandWeaponAngle = -2.45f, cloakBillow = 1.55f, sashPhase = 18f + u * 6f, expressionIntensity = 0.95f),
                    PieceType.QUEEN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                // Twin synchronized blade-sheathe glints right before the lotus detonates!
                if (u < 0.34f) {
                    val g = sin((u / 0.34f) * PI).toFloat()
                    drawSteelGlint(Offset(atkX - f * h * 0.10f, c.groundY - h * 0.48f), h * 0.36f * g, g, GOLD_LIGHT)
                    drawSteelGlint(Offset(atkX + f * h * 0.06f, c.groundY - h * 0.56f), h * 0.28f * g, g, STEEL_BRIGHT)
                }

                // 42 Moonlit cherry blossoms swirling across the glowing full moon!
                drawDriftingPetals(defC, u, -f, 24, h * 1.45f)
                drawDriftingPetals(moonC, (u * 0.85f + 0.12f).coerceAtMost(1f), f, 18, h * 1.30f)
                if (bloomU > 0f) {
                    drawBallisticSparks(defC, bloomU, 46, h * 1.15f, seed = 577, accentTint = GOLD_LIGHT)
                }
            }
        }
    }

    // =========================================================================
    // 6. KING WINS — SUPREME SHOGUN SKY-DRAGON & SINGLE HORIZON PANEL-SPLIT!!
    // =========================================================================

    private fun DrawScope.drawKingShogunHorizonSplit(c: MangaCtx, tm: TextMeasurer?) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val p = c.p

        val splitY = c.groundY - h * 0.50f

        // Brief stark B&W Horizon Cut Impact Frame (`0.54..0.60`)
        if (p in 0.54f..0.60f) {
            drawRect(Color(0xFFFFFDF7), Offset(0f, c.panelTop - 24f), Size(w, c.panelH + 48f))
            drawMangaSpeedLines(Offset(c.centerX, splitY), 0f, c.panelTop, w, c.panelH, 60, h * 0.30f, INK_SUMI, 0.95f, seed = 661)
            val atkX = c.centerX - f * w * 0.16f
            val defX = c.centerX + f * w * 0.24f
            drawMangaArchetype(RoninFighterPose(Offset(defX, c.groundY), -f, torsoLean = -0.4f, crouch = 0.45f, silhouetteOnly = true), c.defender.type, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f)
            drawMangaArchetype(RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.36f, frontArmAngle = 0.15f, weaponAngle = 0.05f, cloakBillow = 1.8f, silhouetteOnly = true), PieceType.KING, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f)
            // SINGLE RAZOR HORIZONTAL SEAM CLEAVING THE ENTIRE WORLD!
            drawLine(INK_SUMI, Offset(0f, splitY), Offset(w, splitY), strokeWidth = h * 0.24f)
            drawLine(GOLD_IMPERIAL, Offset(0f, splitY), Offset(w, splitY), strokeWidth = h * 0.14f)
            drawLine(Color.White, Offset(0f, splitY), Offset(w, splitY), strokeWidth = h * 0.06f)
            return
        }

        when {
            p < 0.54f -> {
                // Beat A: SLOW-BURN IMPERIAL STORM — Shogun stands motionless as colossal Sky Dragon rises!
                val u = ((p - 0.08f) / 0.46f).coerceIn(0f, 1f)
                drawCourtyardBackdrop(c, tm, skyTop = Color(0xFFECE2D0), skyBot = Color(0xFFBDB6A8), speedAlpha = 0.12f + 0.24f * u, moonTint = GOLD_IMPERIAL)

                val atkX = c.centerX - f * w * 0.24f
                val defX = c.centerX + f * w * 0.24f
                drawGroundShadow(atkX, c.groundY, h * 0.42f)
                drawGroundShadow(defX, c.groundY, h * 0.32f)

                // Immense Golden Sumi-e Sky Dragon spiralling behind the towering Shogun!
                drawSumiGoldenDragon(
                    start = Offset(atkX - f * w * 0.16f, c.groundY - h * 0.24f),
                    end = Offset(atkX + f * w * (0.18f + 0.30f * u), c.groundY - h * (0.58f + 0.24f * u)),
                    amplitude = h * 0.26f,
                    accent = GOLD_IMPERIAL,
                    alpha = (u * 1.25f).coerceIn(0f, 0.94f),
                    phase = u * 7f,
                )
                drawDefenderSimpleBrace(c, Offset(defX, c.groundY), u * 8f, threat = u)
                // Shogun slowly hoisting the colossal Ōdachi into supreme horizontal draw!
                drawMangaArchetype(
                    RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.08f + 0.18f * u, crouch = 0.20f + 0.16f * u, frontArmAngle = -2.0f + 1.8f * u * u, weaponAngle = -2.4f + 2.2f * u * u, cloakBillow = 1.6f, sashPhase = u * 8f, expressionIntensity = 1f),
                    PieceType.KING, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                if (u > 0.55f) {
                    val g = sin(((u - 0.55f) / 0.45f) * PI).toFloat()
                    drawSteelGlint(Offset(atkX + f * h * 0.25f, c.groundY - h * 0.72f), h * 0.50f * g, g, GOLD_LIGHT)
                }
            }

            else -> {
                // Beat B: ICONIC MANGA HORIZON PANEL-SPLIT — Top half shifts cleanly along golden seam!!
                val u = ((p - 0.60f) / 0.33f).coerceIn(0f, 1f)
                val fade = (1f - u).coerceIn(0f, 1f)
                val shiftPx = f * w * 0.032f * sin((u * 1.25f).coerceAtMost(1f) * PI * 0.7f).toFloat()

                // Lower half of split panel (grounded)
                val lowerClip = Path().apply {
                    moveTo(0f, splitY); lineTo(w, splitY); lineTo(w, c.panelTop + c.panelH + 40f); lineTo(0f, c.panelTop + c.panelH + 40f); close()
                }
                clipPath(lowerClip) {
                    drawKingAftermathScene(c, tm, u, fade)
                }
                // Upper half of split panel (VISIBLY SHIFTED HORIZONTALLY along the blazing blade seam!!)
                val upperClip = Path().apply {
                    moveTo(0f, c.panelTop - 40f); lineTo(w, c.panelTop - 40f); lineTo(w, splitY); lineTo(0f, splitY); close()
                }
                clipPath(upperClip) {
                    translate(left = shiftPx, top = -3f * fade) {
                        drawKingAftermathScene(c, tm, u, fade)
                    }
                }

                // Blazing golden-white horizon cut seam splitting the entire manga panel!
                drawLine(INK_SUMI.copy(alpha = 0.85f * fade), Offset(0f, splitY), Offset(w, splitY), strokeWidth = h * 0.14f * fade)
                drawLine(GOLD_IMPERIAL.copy(alpha = 0.96f * fade), Offset(0f, splitY), Offset(w, splitY), strokeWidth = h * 0.075f * fade)
                drawLine(STEEL_BRIGHT.copy(alpha = fade), Offset(0f, splitY), Offset(w, splitY), strokeWidth = h * 0.028f * fade)
                drawBallisticSparks(Offset(c.centerX + f * w * 0.22f, splitY), u, 50, h * 1.15f, seed = 691, accentTint = GOLD_IMPERIAL)
            }
        }
    }

    private fun DrawScope.drawKingAftermathScene(c: MangaCtx, tm: TextMeasurer?, u: Float, fade: Float) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        drawCourtyardBackdrop(c, tm, skyTop = Color(0xFFECE2D0), skyBot = Color(0xFFBDB6A8), speedAlpha = 0.24f * fade, moonTint = GOLD_IMPERIAL)
        val atkX = c.centerX - f * w * 0.16f
        val defX = c.centerX + f * w * (0.24f + 0.08f * u)
        drawGroundShadow(atkX, c.groundY, h * 0.42f)
        drawGroundShadow(defX, c.groundY, h * 0.30f)

        // Roaring Golden Sky Dragon surging cleanly all the way across the panel!
        drawSumiGoldenDragon(
            Offset(atkX - f * h * 0.28f, c.groundY - h * 0.48f),
            Offset(c.centerX + f * w * 0.48f, c.groundY - h * 0.52f),
            amplitude = h * 0.28f,
            accent = GOLD_IMPERIAL,
            alpha = fade * 0.96f,
            phase = 8f + u * 6f,
        )
        // Defender dropping to one knee in sovereign defeat
        drawMangaArchetype(
            RoninFighterPose(Offset(defX, c.groundY), -f, torsoLean = 0.22f * u, crouch = 0.45f + 0.45f * u, frontArmAngle = 0.75f, weaponAngle = 1.5f, sashPhase = 14f, expressionIntensity = 0.15f),
            c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, (1f - (u - 0.45f).coerceAtLeast(0f) * 1.5f).coerceIn(0.18f, 1f),
        )
        // Composed Supreme Shogun finishing follow-through with giant cape billowing!
        drawMangaArchetype(
            RoninFighterPose(Offset(atkX, c.groundY), f, torsoLean = 0.24f, crouch = 0.28f, frontArmAngle = 0.52f, weaponAngle = 0.65f, cloakBillow = 1.85f, sashPhase = 12f + u * 7f, expressionIntensity = 1f),
            PieceType.KING, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
        )
        drawDriftingPetals(Offset(c.centerX, c.groundY - h * 0.50f), u, f, 20, h * 1.25f)
    }

    // =========================================================================
    // SHARED BACKDROP, STAMPS & ARCHETYPE-SPECIFIC DEFENDER BRACE
    // =========================================================================

    private fun DrawScope.drawDefenderSimpleBrace(c: MangaCtx, root: Offset, phase: Float, threat: Float) {
        val h = c.unitH
        val df = -c.facing
        val pose = when (c.defender.type) {
            PieceType.PAWN -> RoninFighterPose(root, df, torsoLean = 0.22f, crouch = 0.48f, frontArmAngle = -0.35f, backArmAngle = 0.65f, weaponAngle = -0.2f, sashPhase = phase, expressionIntensity = 0.85f)
            PieceType.KNIGHT -> RoninFighterPose(root, df, torsoLean = 0.14f, frontArmAngle = -0.25f, weaponAngle = -0.35f, horseRear = 0.28f * threat, gallopPhase = phase * 0.6f, sashPhase = phase, expressionIntensity = 0.85f)
            PieceType.BISHOP -> RoninFighterPose(root, df, torsoLean = 0.04f, frontArmAngle = -0.55f, backArmAngle = 2.4f, hoverHeight = 0.55f + 0.25f * threat, sashPhase = phase, expressionIntensity = 0.90f)
            PieceType.ROOK -> RoninFighterPose(root, df, torsoLean = 0.24f, crouch = 0.56f, frontArmAngle = -1.15f, weaponAngle = -1.55f, sashPhase = phase * 0.6f, expressionIntensity = 0.85f)
            PieceType.QUEEN -> RoninFighterPose(root, df, torsoLean = 0.16f, crouch = 0.28f, frontArmAngle = -1.15f, backArmAngle = 1.35f, weaponAngle = -1.45f, offhandWeaponAngle = 1.95f, cloakBillow = 1.35f, sashPhase = phase, expressionIntensity = 0.90f)
            PieceType.KING -> RoninFighterPose(root, df, torsoLean = 0.06f, crouch = 0.22f, frontArmAngle = -1.30f, weaponAngle = -1.62f, cloakBillow = 1.50f, sashPhase = phase * 0.8f, expressionIntensity = 0.95f)
        }
        drawMangaArchetype(pose, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, 1f)
        if (c.defender.type == PieceType.BISHOP) {
            drawChiMandalaShield(Offset(root.x + df * h * 0.26f, root.y - h * 0.54f), h * 0.36f, phase, crackProgress = threat * 0.78f, alpha = 0.90f)
        }
    }

    private fun DrawScope.drawCourtyardBackdrop(
        c: MangaCtx,
        tm: TextMeasurer?,
        skyTop: Color,
        skyBot: Color,
        speedAlpha: Float,
        moonTint: Color = CRIMSON_SILK,
        horizontalSpeed: Boolean = false,
    ) {
        val w = c.panelW
        val h = c.panelH
        val top = c.panelTop
        drawRect(Brush.verticalGradient(listOf(skyTop, PAPER_MIST, skyBot), startY = top, endY = top + h), Offset(0f, top - 24f), Size(w, h + 48f))
        val moonC = Offset(c.centerX - c.facing * w * 0.04f, top + h * 0.42f)
        drawCircle(moonTint.copy(alpha = 0.16f), h * 0.33f, moonC)
        drawCircle(PAPER_WARM.copy(alpha = 0.34f), h * 0.28f, Offset(moonC.x - 10f, moonC.y - 8f))

        // Distant ink-wash mountain ridge + temple pagoda silhouette
        val ridge = Path().apply {
            moveTo(0f, c.groundY); lineTo(0f, top + h * 0.56f)
            quadraticTo(w * 0.24f, top + h * 0.32f, w * 0.48f, top + h * 0.52f)
            quadraticTo(w * 0.74f, top + h * 0.26f, w, top + h * 0.50f)
            lineTo(w, c.groundY); close()
        }
        drawPath(ridge, INK_WASH.copy(alpha = 0.10f), style = Fill)

        drawMangaScreentoneEdge(0f, top + h * 0.03f, w, h * 0.13f, fromTop = true, color = INK_SUMI, alpha = 0.10f)
        drawMangaScreentoneEdge(0f, top + h * 0.84f, w, h * 0.13f, fromTop = false, color = INK_SUMI, alpha = 0.12f)
        drawMangaSpeedLines(Offset(c.centerX, c.groundY - c.unitH * 0.45f), 0f, top, w, h, 36, c.unitH * 0.54f, INK_SUMI, speedAlpha, seed = c.attacker.type.ordinal * 31 + c.defender.type.ordinal * 7, horizontalOnly = horizontalSpeed)

        drawRect(Brush.verticalGradient(listOf(Color(0xFF28342C).copy(alpha = 0.15f), Color(0xFF1A221D).copy(alpha = 0.32f)), startY = c.groundY, endY = top + h + 24f), Offset(0f, c.groundY), Size(w, top + h - c.groundY + 24f))
        drawLine(INK_SUMI.copy(alpha = 0.72f), Offset(0f, c.groundY), Offset(w, c.groundY), strokeWidth = (h * 0.009f).coerceAtLeast(2.4f))

        if (tm != null) drawMatchupStamps(c, tm)
    }

    private fun DrawScope.drawGroundShadow(x: Float, groundY: Float, radiusX: Float) {
        drawOval(INK_SUMI.copy(alpha = 0.22f), Offset(x - radiusX, groundY - radiusX * 0.14f), Size(radiusX * 2f, radiusX * 0.28f))
    }

    private fun DrawScope.drawMatchupStamps(c: MangaCtx, tm: TextMeasurer, lightOnDark: Boolean = false) {
        val top = c.panelTop + c.panelH * 0.088f
        val margin = c.panelW * 0.042f
        val leftPiece = if (c.facing > 0) c.attacker else c.defender
        val rightPiece = if (c.facing > 0) c.defender else c.attacker
        val kanjiSize = (c.panelH * 0.072f / density).coerceIn(15f, 26f).sp
        val labelSize = (c.panelH * 0.032f / density).coerceIn(9f, 13f).sp
        val kanjiInk = if (lightOnDark) Color(0xFFFFF4E2).copy(alpha = 0.94f) else INK_SUMI.copy(alpha = 0.88f)
        val rightBarInk = if (lightOnDark) GOLD_IMPERIAL.copy(alpha = 0.86f) else INK_SUMI.copy(alpha = 0.82f)
        val leftSubCol = if (lightOnDark) GOLD_LIGHT.copy(alpha = 0.92f) else (if (c.facing > 0) c.atkSash else c.defSash).copy(alpha = 0.90f)
        val rightSubCol = if (lightOnDark) GOLD_LIGHT.copy(alpha = 0.86f) else (if (c.facing > 0) c.defSash else c.atkSash).copy(alpha = 0.90f)

        val lKanji = tm.measure(pieceKanji(leftPiece.type), TextStyle(color = kanjiInk, fontSize = kanjiSize, fontWeight = FontWeight.Black))
        val lSub = tm.measure(pieceStyleLabel(leftPiece.type), TextStyle(color = leftSubCol, fontSize = labelSize, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp))
        val barH = lKanji.size.height * 0.94f
        drawRect(CRIMSON_SILK.copy(alpha = 0.92f), Offset(margin, top + 2f), Size(barH * 0.14f, barH))
        drawText(lKanji, topLeft = Offset(margin + barH * 0.28f, top))
        drawText(lSub, topLeft = Offset(margin + barH * 0.28f + lKanji.size.width + 10f, top + (lKanji.size.height - lSub.size.height) * 0.56f))

        val rKanji = tm.measure(pieceKanji(rightPiece.type), TextStyle(color = kanjiInk, fontSize = kanjiSize, fontWeight = FontWeight.Black))
        val rSub = tm.measure(pieceStyleLabel(rightPiece.type), TextStyle(color = rightSubCol, fontSize = labelSize, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp))
        val rx = c.panelW - margin - rKanji.size.width - barH * 0.28f
        drawRect(rightBarInk, Offset(c.panelW - margin - barH * 0.14f, top + 2f), Size(barH * 0.14f, barH))
        drawText(rKanji, topLeft = Offset(rx, top))
        drawText(rSub, topLeft = Offset(rx - rSub.size.width - 10f, top + (rKanji.size.height - rSub.size.height) * 0.56f))
    }

    private fun computeArchetypeShake(attackerType: PieceType, p: Float, boardW: Float): Offset {
        val mag = when (attackerType) {
            PieceType.PAWN -> if (p in 0.64f..0.72f) boardW * 0.005f * (1f - (p - 0.64f) / 0.08f) else 0f
            PieceType.KNIGHT -> if (p in 0.54f..0.72f) boardW * 0.017f * (1f - (p - 0.54f) / 0.18f) else 0f
            PieceType.BISHOP -> if (p in 0.50f..0.78f) boardW * 0.010f * sin(((p - 0.50f) / 0.28f) * PI).toFloat() else 0f
            PieceType.ROOK -> when {
                p in 0.56f..0.78f -> boardW * 0.026f * (1f - (p - 0.56f) / 0.22f)
                p in 0.16f..0.40f -> boardW * 0.007f * abs(sin(p * 26f))
                else -> 0f
            }
            PieceType.QUEEN -> if (p in 0.64f..0.78f) boardW * 0.015f * (1f - (p - 0.64f) / 0.14f) else 0f
            PieceType.KING -> if (p in 0.54f..0.74f) boardW * 0.020f * (1f - (p - 0.54f) / 0.20f) else 0f
        }
        return if (mag > 0f) Offset(sin(p * 340f) * mag, cos(p * 290f) * mag * 0.75f) else Offset.Zero
    }

    private fun pieceKanji(type: PieceType): String = when (type) {
        PieceType.PAWN -> "合気"
        PieceType.KNIGHT -> "騎馬"
        PieceType.BISHOP -> "陰陽"
        PieceType.ROOK -> "城塞"
        PieceType.QUEEN -> "桜妃"
        PieceType.KING -> "将軍"
    }

    private fun pieceStyleLabel(type: PieceType): String = when (type) {
        PieceType.PAWN -> "AIKIDO"
        PieceType.KNIGHT -> "YARI CAVALRY"
        PieceType.BISHOP -> "ONMYOJI"
        PieceType.ROOK -> "KANABO TITAN"
        PieceType.QUEEN -> "GUREN OBU"
        PieceType.KING -> "SHOGUN"
    }
}
