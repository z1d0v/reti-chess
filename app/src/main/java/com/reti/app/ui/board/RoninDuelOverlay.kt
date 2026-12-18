package com.reti.app.ui.board

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.reti.app.ui.board.RoninFighterRenderer.CRIMSON_DARK
import com.reti.app.ui.board.RoninFighterRenderer.CRIMSON_SILK
import com.reti.app.ui.board.RoninFighterRenderer.GOLD_IMPERIAL
import com.reti.app.ui.board.RoninFighterRenderer.GOLD_LIGHT
import com.reti.app.ui.board.RoninFighterRenderer.INK_SUMI
import com.reti.app.ui.board.RoninFighterRenderer.INK_WASH
import com.reti.app.ui.board.RoninFighterRenderer.IRON_DARK
import com.reti.app.ui.board.RoninFighterRenderer.JADE_CHI
import com.reti.app.ui.board.RoninFighterRenderer.JADE_SILK
import com.reti.app.ui.board.RoninFighterRenderer.PAPER_MIST
import com.reti.app.ui.board.RoninFighterRenderer.PAPER_WARM
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_AMBER
import com.reti.app.ui.board.RoninFighterRenderer.SPARK_HOT
import com.reti.app.ui.board.RoninFighterRenderer.STEEL_BRIGHT
import com.reti.app.ui.board.RoninFighterRenderer.STEEL_EDGE
import com.reti.app.ui.board.RoninFighterRenderer.drawBallisticSparks
import com.reti.app.ui.board.RoninFighterRenderer.drawChiMandalaShield
import com.reti.app.ui.board.RoninFighterRenderer.drawCurvedBladeRibbon
import com.reti.app.ui.board.RoninFighterRenderer.drawDriftingPetals
import com.reti.app.ui.board.RoninFighterRenderer.drawGroundFractureAndDebris
import com.reti.app.ui.board.RoninFighterRenderer.drawImpactBurst
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaScreentoneEdge
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaSpeedLines
import com.reti.app.ui.board.RoninFighterRenderer.drawMangaWarrior
import com.reti.app.ui.board.RoninFighterRenderer.drawSteelGlint
import com.reti.app.ui.board.RoninFighterRenderer.drawSumiGoldenDragon
import com.reti.app.ui.board.RoninFighterRenderer.drawSumiPhantomWarhorse
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-width cinematic ~1,850 ms **Manga Clash Cut-In** duel stage for **Ronin**.
 *
 * Designed in the kinetic graphic-novel lineage of *Vagabond* and *Demon Slayer*:
 * 1. **Act 1 (`0.00..0.14`) — Board Lock-On:** Surrounding chessboard pieces physically step back
 *    and lean inward to watch while an ink-dash streaks from `fromTopLeft` to `toTopLeft`.
 * 2. **Act 2 (`0.10..0.58`) — Widescreen Manga Cut-In & 6 × 6 Active Clash:** A slanted *sumi-e*
 *    manga panel unfolds across the full board width with a moonlit courtyard backdrop, Kanji
 *    matchup stamps, halftone screentone edges, and heroic ~170 dp anatomical warriors executing
 *    piece-specific attacks against piece-specific defender wards & parries.
 * 3. **Act 3 (`0.58..0.65`) — Manga Impact Frame (*黒白反転*):** Stark bone-white panel inversion
 *    with razor-sharp solid black silhouettes and 56 explosive radial *shūchūsen* speed lines.
 * 4. **Act 4 (`0.65..0.88`) — Elemental *Ukiyo-e* Finisher & Piece-Specific Defeat:** Full-panel
 *    calligraphic finishers (Phantom Warhorse cleave, 5-afterimage Iaijutsu dash, Golden Ink Dragon
 *    cleave, Dual-Katana X-Slash, etc.) paired with distinct defender breaks (sliced bamboo *kasa*
 *    hat, shattering 12-bead emerald mandala, cracking *o-yoroi* iron plates, etc.).
 * 5. **Act 5 (`0.88..1.00`) — Ink-Wipe Close:** Panel snaps shut, cherry blossoms settle over the
 *    capture square, and nearby spectator chess pieces calmly step back into place.
 */
object RoninDuelOverlay {

    private data class MangaCtx(
        val p: Float,
        val panelLeft: Float,
        val panelTop: Float,
        val panelW: Float,
        val panelH: Float,
        val centerX: Float,
        val groundY: Float,
        val unitH: Float,        // heroic ~170dp warrior height
        val facing: Float,       // +1f attacker on left -> right, -1f attacker on right -> left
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
        val isImpactFrame: Boolean,
        val shake: Offset,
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

        // ---------------------------------------------------------------------
        // BOARD-LEVEL LAYER: Pre-panel lock-on dash & post-panel victorious settle
        // ---------------------------------------------------------------------
        if (p < 0.20f) {
            val u = (p / 0.20f).coerceIn(0f, 1f)
            val ease = 1f - (1f - u) * (1f - u)
            val pieceFade = (1f - (u - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0f, 1f)
            val cur = Offset(
                fromTopLeft.x + (toTopLeft.x - fromTopLeft.x) * (ease * 0.65f),
                fromTopLeft.y + (toTopLeft.y - fromTopLeft.y) * (ease * 0.65f),
            )
            // Bold calligraphic ink dash trail streaking across the board toward target!
            drawLine(
                color = INK_SUMI.copy(alpha = 0.72f * (1f - u * 0.4f)),
                start = fromC,
                end = Offset(cur.x + squareSize * 0.5f, cur.y + squareSize * 0.5f),
                strokeWidth = squareSize * 0.14f * (1f - u * 0.3f),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = GOLD_IMPERIAL.copy(alpha = 0.85f * (1f - u * 0.3f)),
                start = fromC,
                end = Offset(cur.x + squareSize * 0.5f, cur.y + squareSize * 0.5f),
                strokeWidth = squareSize * 0.045f,
                cap = StrokeCap.Round,
            )
            // Crimson-gold dojo duel ring locking onto the capture square
            drawCircle(
                color = CRIMSON_SILK.copy(alpha = 0.85f * pieceFade),
                radius = squareSize * (0.52f + 0.32f * (1f - ease)),
                center = targetC,
                style = Stroke(width = squareSize * 0.055f),
            )
            drawPiece(defender, set, toTopLeft, squareSize, alpha = pieceFade, rotationDeg = defenderRotationBase)
            drawPiece(attacker, set, cur, squareSize, alpha = pieceFade, rotationDeg = attackerRotationBase, scale = 1f + 0.12f * ease)
        } else if (p > 0.84f) {
            // Victorious piece crystallizing firmly onto destination square amidst drifting petals!
            val u = ((p - 0.84f) / 0.16f).coerceIn(0f, 1f)
            val settle = 1f - (1f - u) * (1f - u)
            drawPiece(
                attacker,
                set,
                Offset(toTopLeft.x, toTopLeft.y - (1f - settle) * squareSize * 0.16f),
                squareSize,
                alpha = settle,
                rotationDeg = attackerRotationBase,
                scale = 1f + 0.14f * (1f - settle),
            )
            drawDriftingPetals(targetC, u, if (toTopLeft.x >= fromTopLeft.x) 1f else -1f, 12, squareSize * 1.3f)
        }

        // ---------------------------------------------------------------------
        // CINEMATIC WIDESCREEN MANGA CUT-IN PANEL (p = 0.08 .. 0.93)
        // ---------------------------------------------------------------------
        if (p !in 0.08f..0.93f) return

        val openT = ((p - 0.08f) / 0.10f).coerceIn(0f, 1f)
        val closeT = ((0.93f - p) / 0.10f).coerceIn(0f, 1f)
        val panelEnv = minOf(
            1f - (1f - openT) * (1f - openT) * (1f - openT),
            closeT * closeT * (3f - 2f * closeT),
        ).coerceIn(0f, 1f)

        // Subtle atmospheric dim on the rest of the board (leaving spectator pieces clearly visible!)
        drawRect(
            color = Color(0xFF0C100E).copy(alpha = 0.56f * panelEnv),
            topLeft = Offset.Zero,
            size = Size(boardW, boardH),
        )

        // Dynamic slanted widescreen manga panel centered cleanly across the board
        val fullPanelH = boardH * 0.56f
        val curH = fullPanelH * panelEnv
        val centerY = boardH * 0.50f
        val topY = centerY - curH * 0.5f
        val botY = centerY + curH * 0.5f
        val slant = boardH * 0.024f * panelEnv

        // Authentic 2–3 frame Manga Impact Inversion right at decisive strike (p = 0.585..0.645)!
        val isImpactFrame = p in 0.585f..0.645f

        // Heavy cinematic camera shake on defender parry clash & finishing blow!
        val shakeMag = when {
            isImpactFrame -> boardW * 0.016f
            p in 0.645f..0.78f -> {
                val su = (p - 0.645f) / 0.135f
                boardW * (if (attacker.type == PieceType.ROOK || attacker.type == PieceType.KING) 0.022f else 0.013f) * (1f - su)
            }
            p in 0.42f..0.52f -> {
                val su = (p - 0.42f) / 0.10f
                boardW * 0.008f * (1f - su)
            }
            else -> 0f
        }
        val shake = Offset(
            if (shakeMag > 0f) sin(p * 340f) * shakeMag else 0f,
            if (shakeMag > 0f) cos(p * 290f) * shakeMag * 0.72f else 0f,
        )

        val panelClip = Path().apply {
            moveTo(-4f, topY + slant)
            lineTo(boardW + 4f, topY - slant)
            lineTo(boardW + 4f, botY - slant)
            lineTo(-4f, botY + slant)
            close()
        }

        // Facing: keep attacker always sweeping heroically left -> right (or mirror if attacking right -> left)
        val facing = if (toTopLeft.x >= fromTopLeft.x) 1f else -1f

        val ctx = MangaCtx(
            p = p,
            panelLeft = 0f,
            panelTop = centerY - fullPanelH * 0.5f,
            panelW = boardW,
            panelH = fullPanelH,
            centerX = boardW * 0.5f + shake.x,
            groundY = centerY + fullPanelH * 0.34f + shake.y,
            unitH = fullPanelH * 0.68f,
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
            isImpactFrame = isImpactFrame,
            shake = shake,
        )

        clipPath(panelClip) {
            drawMangaPanelBackdrop(ctx, textMeasurer)
            drawMangaDuelChoreography(ctx)
        }

        // Crisp double-inked manga panel border + inner warm washi accent line!
        val borderOuter = (boardW * 0.011f).coerceAtLeast(5f)
        val borderInner = (boardW * 0.003f).coerceAtLeast(1.8f)
        drawLine(INK_SUMI, Offset(-4f, topY + slant), Offset(boardW + 4f, topY - slant), strokeWidth = borderOuter)
        drawLine(INK_SUMI, Offset(-4f, botY + slant), Offset(boardW + 4f, botY - slant), strokeWidth = borderOuter)
        val accentEdge = if (isImpactFrame) CRIMSON_SILK else GOLD_IMPERIAL.copy(alpha = 0.85f * panelEnv)
        drawLine(accentEdge, Offset(0f, topY + slant + borderOuter * 0.72f), Offset(boardW, topY - slant + borderOuter * 0.72f), strokeWidth = borderInner)
        drawLine(accentEdge, Offset(0f, botY + slant - borderOuter * 0.72f), Offset(boardW, botY - slant - borderOuter * 0.72f), strokeWidth = borderInner)
    }

    // =========================================================================
    // 1. SUMI-E COURTYARD MANGA PANEL BACKDROP & CALLIGRAPHY STAMPS
    // =========================================================================

    private fun DrawScope.drawMangaPanelBackdrop(c: MangaCtx, textMeasurer: TextMeasurer?) {
        val w = c.panelW
        val h = c.panelH
        val top = c.panelTop

        if (c.isImpactFrame) {
            // STARK MANGA IMPACT INVERSION FRAME (Bone-White + Razor Black Radial Shuchusen!)
            drawRect(color = Color(0xFFFFFDF7), topLeft = Offset(0f, top - 24f), size = Size(w, h + 48f))
            drawMangaSpeedLines(
                focalPoint = Offset(c.centerX + c.facing * w * 0.06f, c.groundY - c.unitH * 0.52f),
                panelLeft = 0f,
                panelTop = top,
                panelWidth = w,
                panelHeight = h,
                lineCount = 58,
                innerClearRadius = c.unitH * 0.34f,
                color = INK_SUMI,
                alpha = 0.94f,
                seed = 991,
            )
            return
        }

        // Warm washi parchment -> misty celadon dojo horizon gradient!
        val isUpset = pieceValue(c.defender.type) - pieceValue(c.attacker.type) >= 2
        val skyTop = if (isUpset && c.p > 0.55f) Color(0xFFF3DDD5) else PAPER_WARM
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(skyTop, PAPER_MIST, Color(0xFFC5D4C6)),
                startY = top,
                endY = top + h,
            ),
            topLeft = Offset(0f, top - 24f),
            size = Size(w, h + 48f),
        )

        // Giant atmospheric pale crimson / ivory moon rising behind the warriors!
        val moonC = Offset(c.centerX - c.facing * w * 0.04f, top + h * 0.42f)
        val moonR = h * 0.34f
        drawCircle(
            color = (if (isUpset) CRIMSON_SILK else Color(0xFFD74E3E)).copy(alpha = 0.16f),
            radius = moonR,
            center = moonC,
        )
        drawCircle(
            color = PAPER_WARM.copy(alpha = 0.36f),
            radius = moonR * 0.86f,
            center = Offset(moonC.x - moonR * 0.04f, moonC.y - moonR * 0.03f),
        )

        // Distant sumi-e ink-wash mountain ridge & temple pagoda roofline silhouettes!
        val ridge = Path().apply {
            moveTo(0f, c.groundY)
            lineTo(0f, top + h * 0.56f)
            quadraticTo(w * 0.22f, top + h * 0.32f, w * 0.44f, top + h * 0.52f)
            quadraticTo(w * 0.72f, top + h * 0.26f, w, top + h * 0.50f)
            lineTo(w, c.groundY)
            close()
        }
        drawPath(ridge, INK_WASH.copy(alpha = 0.10f), style = Fill)

        // Layered temple torii / pagoda silhouette tucked cleanly on horizon
        val px = c.centerX + c.facing * w * 0.31f
        val py = c.groundY - h * 0.06f
        val pagoda = Path().apply {
            moveTo(px - w * 0.09f, py)
            lineTo(px - w * 0.06f, py - h * 0.14f)
            lineTo(px - w * 0.11f, py - h * 0.15f)
            lineTo(px - w * 0.04f, py - h * 0.24f)
            lineTo(px - w * 0.07f, py - h * 0.25f)
            lineTo(px, py - h * 0.35f)
            lineTo(px + w * 0.07f, py - h * 0.25f)
            lineTo(px + w * 0.04f, py - h * 0.24f)
            lineTo(px + w * 0.11f, py - h * 0.15f)
            lineTo(px + w * 0.06f, py - h * 0.14f)
            lineTo(px + w * 0.09f, py)
            close()
        }
        drawPath(pagoda, INK_WASH.copy(alpha = 0.14f), style = Fill)

        // Subtle classic manga Ben-Day halftone screentone dots framing top & bottom!
        drawMangaScreentoneEdge(0f, top + h * 0.03f, w, h * 0.13f, fromTop = true, color = INK_SUMI, alpha = 0.11f)
        drawMangaScreentoneEdge(0f, top + h * 0.84f, w, h * 0.13f, fromTop = false, color = INK_SUMI, alpha = 0.13f)

        // Dynamic radial manga shuchusen speed-lines intensifying during clash & finisher!
        val speedAlpha = when {
            c.p in 0.28f..0.585f -> 0.24f + 0.18f * sin(((c.p - 0.28f) / 0.305f) * PI).toFloat()
            c.p in 0.645f..0.85f -> 0.36f * (1f - (c.p - 0.645f) / 0.205f)
            else -> 0.12f
        }
        drawMangaSpeedLines(
            focalPoint = Offset(c.centerX, c.groundY - c.unitH * 0.45f),
            panelLeft = 0f,
            panelTop = top,
            panelWidth = w,
            panelHeight = h,
            lineCount = 38,
            innerClearRadius = c.unitH * 0.54f,
            color = INK_SUMI,
            alpha = speedAlpha,
            seed = c.attacker.type.ordinal * 31 + c.defender.type.ordinal * 7,
        )

        // Grounded calligraphic stone courtyard floor + horizon brush stroke!
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(0xFF28342C).copy(alpha = 0.16f), Color(0xFF1A221D).copy(alpha = 0.34f)),
                startY = c.groundY,
                endY = top + h + 24f,
            ),
            topLeft = Offset(0f, c.groundY),
            size = Size(w, top + h - c.groundY + 24f),
        )
        drawLine(INK_SUMI.copy(alpha = 0.72f), Offset(0f, c.groundY), Offset(w, c.groundY), strokeWidth = (h * 0.009f).coerceAtLeast(2.4f))

        // Traditional Japanese calligraphy duel stamps + vermilion hanko seal in upper corners!
        if (textMeasurer != null) {
            drawMatchupCalligraphyStamps(c, textMeasurer)
        }
    }

    private fun DrawScope.drawMatchupCalligraphyStamps(c: MangaCtx, textMeasurer: TextMeasurer) {
        val top = c.panelTop + c.panelH * 0.09f
        val margin = c.panelW * 0.042f
        val leftPiece = if (c.facing > 0) c.attacker else c.defender
        val rightPiece = if (c.facing > 0) c.defender else c.attacker
        val leftAccent = if (c.facing > 0) c.atkSash else c.defSash
        val rightAccent = if (c.facing > 0) c.defSash else c.atkSash

        val kanjiSize = (c.panelH * 0.072f / density).coerceIn(15f, 26f).sp
        val labelSize = (c.panelH * 0.032f / density).coerceIn(9f, 13f).sp

        // Left warrior stamp + vermilion hanko square
        val lKanji = textMeasurer.measure(
            pieceKanji(leftPiece.type),
            style = TextStyle(color = INK_SUMI.copy(alpha = 0.88f), fontSize = kanjiSize, fontWeight = FontWeight.Black),
        )
        val lSub = textMeasurer.measure(
            pieceDisciplineLabel(leftPiece.type),
            style = TextStyle(color = leftAccent.copy(alpha = 0.90f), fontSize = labelSize, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
        )
        val boxS = lKanji.size.height * 0.96f
        drawRect(CRIMSON_SILK.copy(alpha = 0.88f), Offset(margin, top + 2f), Size(boxS * 0.14f, boxS))
        drawText(lKanji, topLeft = Offset(margin + boxS * 0.28f, top))
        drawText(lSub, topLeft = Offset(margin + boxS * 0.28f + lKanji.size.width + 10f, top + (lKanji.size.height - lSub.size.height) * 0.56f))

        // Right warrior stamp
        val rKanji = textMeasurer.measure(
            pieceKanji(rightPiece.type),
            style = TextStyle(color = INK_SUMI.copy(alpha = 0.88f), fontSize = kanjiSize, fontWeight = FontWeight.Black),
        )
        val rSub = textMeasurer.measure(
            pieceDisciplineLabel(rightPiece.type),
            style = TextStyle(color = rightAccent.copy(alpha = 0.90f), fontSize = labelSize, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp),
        )
        val rx = c.panelW - margin - rKanji.size.width - boxS * 0.28f
        drawRect(INK_SUMI.copy(alpha = 0.82f), Offset(c.panelW - margin - boxS * 0.14f, top + 2f), Size(boxS * 0.14f, boxS))
        drawText(rKanji, topLeft = Offset(rx, top))
        drawText(rSub, topLeft = Offset(rx - rSub.size.width - 10f, top + (rKanji.size.height - rSub.size.height) * 0.56f))
    }

    // =========================================================================
    // 2. HEROIC 6 × 6 MATCHUP CHOREOGRAPHY DISPATCHER
    // =========================================================================

    private fun DrawScope.drawMangaDuelChoreography(c: MangaCtx) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH

        // Ground contact shadows anchoring both warriors solidly on the courtyard floor!
        fun drawGroundShadows(atkX: Float, defX: Float) {
            if (c.isImpactFrame) return
            drawOval(INK_SUMI.copy(alpha = 0.24f), Offset(atkX - h * 0.30f, c.groundY - h * 0.045f), Size(h * 0.60f, h * 0.09f))
            drawOval(INK_SUMI.copy(alpha = 0.22f), Offset(defX - h * 0.30f, c.groundY - h * 0.045f), Size(h * 0.60f, h * 0.09f))
        }

        // Phase timelines:
        //   Standoff:      0.08 .. 0.28
        //   Active Clash:  0.28 .. 0.585 (Attacker opening strike × Defender active counter-defense!)
        //   Impact Frame:  0.585 .. 0.645 (Stark B&W silhouette flash!)
        //   Finisher:      0.645 .. 0.93 (Elemental ukiyo-e finisher + Defender piece-specific defeat!)
        when {
            c.p < 0.28f -> {
                val u = ((c.p - 0.08f) / 0.20f).coerceIn(0f, 1f)
                val ease = 1f - (1f - u) * (1f - u)
                val atkX = c.centerX - f * w * (0.34f - 0.06f * ease)
                val defX = c.centerX + f * w * (0.34f - 0.06f * ease)
                drawGroundShadows(atkX, defX)

                // Summon pre-clash spirit previews (Knight's warhorse silhouette / Bishop's mandala!)
                if (c.attacker.type == PieceType.KNIGHT) {
                    drawSumiPhantomWarhorse(Offset(atkX - f * h * 0.14f, c.groundY - h * 0.10f), f, h * 1.05f, c.atkSash, alpha = ease * 0.68f, phase = u * 4f)
                }
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = 0f, crack = 0f, phase = u * 5f, alpha = 1f)
                drawAttackerStandoff(c, Offset(atkX, c.groundY), u)
            }

            c.p < 0.585f -> {
                val u = ((c.p - 0.28f) / 0.305f).coerceIn(0f, 1f)
                drawMidClashExchange(c, u, ::drawGroundShadows)
            }

            c.isImpactFrame -> {
                val u = ((c.p - 0.585f) / 0.060f).coerceIn(0f, 1f)
                drawMangaImpactFrame(c, u)
            }

            else -> {
                val u = ((c.p - 0.645f) / 0.285f).coerceIn(0f, 1f)
                drawElementalFinisherAndDefeat(c, u, ::drawGroundShadows)
            }
        }
    }

    // -------------------------------------------------------------------------
    // BEAT 1: Attacker Class Standoff Stance
    // -------------------------------------------------------------------------

    private fun DrawScope.drawAttackerStandoff(c: MangaCtx, root: Offset, u: Float) {
        val h = c.unitH
        val f = c.facing
        val pose = when (c.attacker.type) {
            PieceType.PAWN -> RoninFighterPose(
                // Iconic coiled low iaijutsu stance — hand gripped on katana hilt at scabbard!
                root, f, torsoLean = 0.42f * u, crouch = 0.66f * u,
                frontArmAngle = 1.65f, backArmAngle = 1.95f, weaponAngle = 2.68f,
                sashPhase = u * 6f, expressionIntensity = 0.5f + 0.5f * u,
            )
            PieceType.KNIGHT -> RoninFighterPose(
                // Whirling naginata ready behind horned kabuto!
                root, f, torsoLean = 0.26f * u, crouch = 0.34f * u,
                frontArmAngle = -0.85f, backArmAngle = 1.2f, weaponAngle = -1.75f + u * 5.2f,
                spinBlur = u * 0.72f, sashPhase = u * 7f, expressionIntensity = 0.7f,
            )
            PieceType.BISHOP -> RoninFighterPose(
                // Centered martial monk twirling twin-ended jade bo-staff!
                root, f, torsoLean = 0.12f * u, crouch = 0.28f * u,
                frontArmAngle = -0.65f, backArmAngle = 1.35f, weaponAngle = -0.95f + u * 6.0f,
                spinBlur = u * 0.85f, cloakBillow = 1.1f, sashPhase = u * 6f, expressionIntensity = 0.7f,
            )
            PieceType.ROOK -> RoninFighterPose(
                // Towering fortress titan hoisting colossal spiked tetsubo onto shoulder!
                root, f, torsoLean = 0.16f * u, crouch = 0.42f * u,
                frontArmAngle = -1.65f, backArmAngle = 0.75f, weaponAngle = -2.35f,
                sashPhase = u * 4f, expressionIntensity = 0.75f,
            )
            PieceType.QUEEN -> RoninFighterPose(
                // Empress spreading twin curved katanas wide as furisode silk billows!
                root, f, torsoLean = 0.22f * u, crouch = 0.26f * u,
                frontArmAngle = -1.45f, backArmAngle = 1.95f, weaponAngle = -1.95f, offhandWeaponAngle = 2.55f,
                cloakBillow = 1.3f, sashPhase = u * 7f, expressionIntensity = 0.8f,
            )
            PieceType.KING -> RoninFighterPose(
                // Shogun high jodan-no-kamae raising colossal Odachi skyward!
                root, f, torsoLean = 0.10f * u, crouch = 0.22f * u,
                frontArmAngle = -1.85f, backArmAngle = 0.85f, weaponAngle = -2.42f,
                cloakBillow = 1.4f, sashPhase = u * 5f, expressionIntensity = 0.85f,
            )
        }
        drawMangaWarrior(pose, c.attacker.type, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f)
        // Signature anime steel glint right before launching!
        if (u > 0.55f) {
            val g = sin(((u - 0.55f) / 0.45f) * PI).toFloat()
            val glintPos = if (c.attacker.type == PieceType.PAWN) {
                Offset(root.x + f * h * 0.06f, root.y - h * 0.42f)
            } else {
                Offset(root.x + f * h * 0.22f, root.y - h * 0.86f)
            }
            drawSteelGlint(glintPos, h * 0.34f * g, g, if (c.attacker.type == PieceType.KING) GOLD_LIGHT else STEEL_BRIGHT)
        }
    }

    // -------------------------------------------------------------------------
    // BEAT 2: Interactive 6 × 6 Mid-Clash Exchange (Attacker Assault × Defender Counter!)
    // -------------------------------------------------------------------------

    private fun DrawScope.drawMidClashExchange(
        c: MangaCtx,
        u: Float,
        drawGroundShadows: (Float, Float) -> Unit,
    ) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val clashPeak = 0.48f
        val pre = (u / clashPeak).coerceIn(0f, 1f)
        val post = ((u - clashPeak) / (1f - clashPeak)).coerceIn(0f, 1f)

        // Heavy defenders (Rook/King) hold ground stubbornly; agile defenders (Pawn/Knight) step & counter!
        val defPush = when (c.defender.type) {
            PieceType.ROOK -> 0.03f * post
            PieceType.KING -> 0.05f * post
            PieceType.BISHOP -> 0.04f * post
            else -> 0.08f * post
        }
        val defX = c.centerX + f * w * (0.24f + defPush)

        when (c.attacker.type) {
            PieceType.PAWN -> {
                // Coiled flash-lunge probing defender's guard before the supersonic pass-through!
                val atkX = c.centerX - f * w * (0.28f - 0.22f * pre)
                drawGroundShadows(atkX, defX)
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = post * 0.85f, crack = post * 0.72f, phase = 5f + u * 10f, alpha = 1f)
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.54f, 0.68f, -0.30f + 0.4f * post, 2.0f, -0.15f + 0.3f * post, sashPhase = 7f + u * 12f, expressionIntensity = 0.95f),
                    PieceType.PAWN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                if (post > 0f) {
                    val hit = Offset(c.centerX + f * w * 0.07f, c.groundY - h * 0.50f)
                    drawSteelGlint(hit, h * 0.42f * (1f - post), 1f - post, STEEL_BRIGHT)
                    drawBallisticSparks(hit, post, 26, h * 0.75f, seed = 201)
                }
            }

            PieceType.KNIGHT -> {
                // PHANTOM WARHORSE CHARGE + SOARING AERIAL NAGINATA DIVE INTO DEFENDER'S WARD!
                val leapY = -sin(pre * PI).toFloat() * h * 0.42f
                val atkX = c.centerX - f * w * (0.28f - 0.24f * pre)
                drawGroundShadows(atkX, defX)
                drawSumiPhantomWarhorse(
                    Offset(atkX - f * h * 0.06f, c.groundY - h * 0.08f + leapY * 0.45f),
                    f, h * 1.22f, c.atkSash, alpha = 0.88f, phase = 4f + u * 9f,
                )
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = post * 1.05f, crack = post * 0.85f, phase = 5f + u * 11f, alpha = 1f)
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY + leapY), f, 0.44f, 0.24f, -0.45f + 1.05f * pre, 1.55f, -0.70f + 1.40f * pre, spinBlur = (1f - pre) * 0.8f, sashPhase = 8f + u * 12f, expressionIntensity = 1f),
                    PieceType.KNIGHT, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                if (pre > 0.35f) {
                    val tFade = sin(((u - 0.16f) / 0.84f).coerceIn(0f, 1f) * PI).toFloat()
                    drawLine(c.atkSash.copy(alpha = 0.62f * tFade), Offset(atkX, c.groundY + leapY - h * 0.55f), Offset(defX - f * h * 0.12f, c.groundY - h * 0.48f), strokeWidth = h * 0.078f, cap = StrokeCap.Round)
                    drawLine(STEEL_BRIGHT.copy(alpha = 0.96f * tFade), Offset(atkX, c.groundY + leapY - h * 0.55f), Offset(defX - f * h * 0.12f, c.groundY - h * 0.48f), strokeWidth = h * 0.026f, cap = StrokeCap.Round)
                }
                if (post > 0f) {
                    val clash = Offset(defX - f * h * 0.18f, c.groundY - h * 0.48f)
                    drawSteelGlint(clash, h * 0.48f * (1f - post), 1f - post, SPARK_HOT)
                    drawBallisticSparks(clash, post, 34, h * 0.85f, seed = 317)
                }
            }

            PieceType.BISHOP -> {
                // FLYING SOHEI MARTIAL ROUNDHOUSE KICK WITH EMERALD GALE RIBBON!
                val leapY = -sin(u * PI).toFloat() * h * 0.34f
                val kickExt = sin(pre * PI).toFloat()
                val atkX = c.centerX - f * w * (0.28f - 0.24f * pre)
                drawGroundShadows(atkX, defX)
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = post * 1.1f, crack = post * 0.85f, phase = 5f + u * 10f, alpha = 1f)
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY + leapY), f, -0.20f * kickExt + 0.24f * (1f - kickExt), 0.18f, -1.35f, 1.45f, -2.1f, frontKick = kickExt, cloakBillow = 1.35f, sashPhase = 7f + u * 12f, expressionIntensity = 0.95f),
                    PieceType.BISHOP, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                if (u in 0.14f..0.78f) {
                    val wa = sin(((u - 0.14f) / 0.64f) * PI).toFloat()
                    drawCurvedBladeRibbon(Offset(atkX, c.groundY + leapY - h * 0.45f), h * 0.56f, if (f > 0) 0.65f else (PI.toFloat() - 0.65f), -f * 2.1f * pre, JADE_CHI, STEEL_BRIGHT, wa * 0.92f, h * 0.105f)
                }
                if (post > 0f) {
                    val hit = Offset(defX - f * h * 0.16f, c.groundY - h * 0.52f)
                    drawImpactBurst(hit, post, JADE_CHI, h * 0.72f, ringScale = 0.55f)
                    drawBallisticSparks(hit, post, 28, h * 0.82f, seed = 419, accentTint = JADE_CHI)
                }
            }

            PieceType.ROOK -> {
                // ARMORED FORTRESS CHARGE — UPWARD IRON TETSUBO GUARD-BREAKER!
                val atkX = c.centerX - f * w * (0.28f - 0.20f * pre)
                drawGroundShadows(atkX, defX)
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = post * 1.2f, crack = post * 0.92f, phase = 5f + u * 8f, alpha = 1f)
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.26f, 0.46f, 0.55f - 2.35f * pre, 1.1f, 0.90f - 3.0f * pre, sashPhase = 6f + u * 8f, expressionIntensity = 0.95f),
                    PieceType.ROOK, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                if (post > 0f) {
                    val hit = Offset(c.centerX + f * w * 0.06f, c.groundY - h * 0.52f)
                    drawSteelGlint(hit, h * 0.46f * (1f - post), 1f - post, SPARK_AMBER)
                    drawBallisticSparks(hit, post, 36, h * 0.90f, seed = 509, accentTint = SPARK_AMBER)
                }
            }

            PieceType.QUEEN -> {
                // HIGH-SPEED TWIN-KATANA WHIRLWIND FLURRY!
                val flurry = sin(u * PI).toFloat()
                val atkX = c.centerX - f * w * (0.28f - 0.22f * u)
                drawGroundShadows(atkX, defX)
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = flurry * 0.95f, crack = u * 0.82f, phase = 5f + u * 13f, alpha = 1f)
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY - flurry * h * 0.14f), f, 0.32f, 0.30f, -1.8f + u * 4.6f, 1.9f - u * 4.4f, -2.2f + u * 5.4f, offhandWeaponAngle = 2.4f - u * 5.2f, cloakBillow = 1.4f, sashPhase = 7f + u * 15f, expressionIntensity = 1f),
                    PieceType.QUEEN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                val pivot = Offset(c.centerX + f * w * 0.03f, c.groundY - h * 0.50f)
                drawCurvedBladeRibbon(pivot, h * 0.66f, if (f > 0) -2.1f else (-PI.toFloat() + 2.1f), f * 2.5f * u, c.atkTrim, STEEL_BRIGHT, flurry * 0.90f, h * 0.095f)
                drawCurvedBladeRibbon(pivot, h * 0.54f, if (f > 0) 0.85f else (PI.toFloat() - 0.85f), -f * 2.3f * u, c.atkSash, STEEL_BRIGHT, flurry * 0.84f, h * 0.082f)
                if (u > 0.30f) {
                    drawBallisticSparks(pivot, (u - 0.30f) / 0.70f, 32, h * 0.85f, seed = 613)
                }
            }

            PieceType.KING -> {
                // SHOGUN HEAVY ODACHI GUARD-BREAKER CLASH!
                val atkX = c.centerX - f * w * (0.28f - 0.20f * pre)
                drawGroundShadows(atkX, defX)
                drawDefenderActiveGuard(c, Offset(defX, c.groundY), recoil = post * 1.15f, crack = post * 0.90f, phase = 5f + u * 8f, alpha = 1f)
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.26f * pre, 0.32f, -1.85f + 2.0f * pre, 1.05f, -2.50f + 2.35f * pre, cloakBillow = 1.45f, sashPhase = 6f + u * 9f, expressionIntensity = 1f),
                    PieceType.KING, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                if (post > 0f) {
                    val hit = Offset(c.centerX + f * w * 0.07f, c.groundY - h * 0.54f)
                    drawSteelGlint(hit, h * 0.52f * (1f - post), 1f - post, GOLD_LIGHT)
                    drawBallisticSparks(hit, post, 38, h * 0.92f, seed = 719, accentTint = GOLD_IMPERIAL)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // BEAT 3: STARK B&W MANGA IMPACT FRAME (黒白反転 — 2–3 Frames at Peak Strike!)
    // -------------------------------------------------------------------------

    private fun DrawScope.drawMangaImpactFrame(c: MangaCtx, u: Float) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val atkX = if (c.attacker.type == PieceType.PAWN) c.centerX + f * w * 0.22f else c.centerX - f * w * 0.04f
        val defX = c.centerX + f * w * (if (c.attacker.type == PieceType.PAWN) -0.02f else 0.26f)

        // Razor-sharp solid black manga silhouettes frozen at the exact millisecond of contact!
        drawMangaWarrior(
            RoninFighterPose(Offset(defX, c.groundY), -f, -0.45f, 0.52f, -1.6f, 1.3f, -2.0f, cloakBillow = 1.5f, silhouetteOnly = true),
            c.defender.type, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f,
        )
        drawMangaWarrior(
            RoninFighterPose(Offset(atkX, c.groundY), f, 0.44f, 0.45f, 0.55f, 1.3f, 0.35f, offhandWeaponAngle = -1.6f, cloakBillow = 1.5f, silhouetteOnly = true),
            c.attacker.type, INK_SUMI, INK_SUMI, Color.White, INK_SUMI, h, 1f,
        )

        // Jagged calligraphic lightning cleave slicing across the ENTIRE manga panel!
        val slashY = c.groundY - h * 0.50f
        val cut = Path().apply {
            moveTo(0f, slashY + f * h * 0.22f)
            lineTo(w * 0.34f, slashY + f * h * 0.04f)
            lineTo(w * 0.52f, slashY - f * h * 0.09f)
            lineTo(w, slashY - f * h * 0.24f)
        }
        drawPath(cut, INK_SUMI, style = Stroke(width = h * (0.24f - 0.06f * u), cap = StrokeCap.Round, join = StrokeJoin.Miter))
        drawPath(cut, Color.White, style = Stroke(width = h * (0.095f - 0.02f * u), cap = StrokeCap.Round, join = StrokeJoin.Miter))

        // Secondary diagonal slash for Queen's X-Cross or Giant-Slayer upset!
        if (c.attacker.type == PieceType.QUEEN || pieceValue(c.defender.type) - pieceValue(c.attacker.type) >= 2) {
            val cross = Path().apply {
                moveTo(0f, slashY - f * h * 0.24f)
                lineTo(w * 0.52f, slashY + f * h * 0.04f)
                lineTo(w, slashY + f * h * 0.24f)
            }
            drawPath(cross, CRIMSON_SILK, style = Stroke(width = h * 0.14f, cap = StrokeCap.Round))
            drawPath(cross, Color.White, style = Stroke(width = h * 0.055f, cap = StrokeCap.Round))
        }
    }

    // -------------------------------------------------------------------------
    // BEAT 4: ELEMENTAL UKIYO-E FINISHER & PIECE-SPECIFIC MANGA DEFEAT!
    // -------------------------------------------------------------------------

    private fun DrawScope.drawElementalFinisherAndDefeat(
        c: MangaCtx,
        u: Float,
        drawGroundShadows: (Float, Float) -> Unit,
    ) {
        val f = c.facing
        val w = c.panelW
        val h = c.unitH
        val settle = 1f - (1f - u) * (1f - u)
        val fade = (1f - u).coerceIn(0f, 1f)

        val atkX = when (c.attacker.type) {
            // Pawn completed supersonic flash-dash ALL THE WAY PAST defender!
            PieceType.PAWN -> c.centerX + f * w * 0.30f
            else -> c.centerX - f * w * (0.06f - 0.05f * settle)
        }
        val defX = when (c.attacker.type) {
            PieceType.PAWN -> c.centerX - f * w * (0.05f + 0.06f * settle)
            else -> c.centerX + f * w * (0.24f + (if (c.defender.type == PieceType.ROOK) 0.05f else 0.12f) * settle)
        }
        drawGroundShadows(atkX, defX)

        // Pre-warrior full-panel elemental spirits (Knight's rearing Warhorse / King's Golden Dragon)!
        when (c.attacker.type) {
            PieceType.KNIGHT -> drawSumiPhantomWarhorse(
                Offset(c.centerX - f * w * 0.02f, c.groundY - h * 0.06f),
                f, h * 1.40f, c.atkSash, alpha = fade * 0.92f, phase = 12f + u * 8f,
            )
            PieceType.ROOK -> drawGroundFractureAndDebris(Offset(c.centerX + f * w * 0.10f, c.groundY), u, h * 1.15f)
            else -> Unit
        }

        // 1. Defender taking piece-specific manga defeat & guard-shatter!
        drawDefenderPieceSpecificDefeat(c, Offset(defX, c.groundY), u)

        // 2. Attacker heroic finishing pose!
        when (c.attacker.type) {
            PieceType.PAWN -> {
                // 5 ghostly ink speed-afterimages streaking behind the composed back-to-back Ronin!
                val startDash = c.centerX - f * w * 0.30f
                for (ghost in 5 downTo 1) {
                    val gt = (1f - ghost * 0.14f).coerceAtLeast(0.05f)
                    val gx = startDash + (atkX - startDash) * gt
                    drawMangaWarrior(
                        RoninFighterPose(Offset(gx, c.groundY), f, 0.56f, 0.68f, -0.2f, 2.0f, -0.08f, sashPhase = 10f + ghost),
                        PieceType.PAWN, STEEL_EDGE, INK_WASH, c.atkTrim, c.atkSash, h, alpha = (0.38f - ghost * 0.06f) * fade,
                    )
                }
                // Composed Ronin calmly clicking katana home into scabbard!
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.08f, 0.22f, 1.52f, 1.95f, 2.60f, sashPhase = 14f + u * 4f, expressionIntensity = 0.85f),
                    PieceType.PAWN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                // Colossal delayed crimson-and-white horizontal Iaijutsu slice tearing across the defender!
                val slashY = c.groundY - h * 0.50f
                val span = w * (0.28f + 0.20f * u)
                drawLine(INK_SUMI.copy(alpha = 0.78f * fade), Offset(defX - span, slashY + h * 0.08f), Offset(defX + span, slashY - h * 0.08f), strokeWidth = h * 0.13f * fade, cap = StrokeCap.Round)
                drawLine(CRIMSON_SILK.copy(alpha = 0.90f * fade), Offset(defX - span, slashY + h * 0.08f), Offset(defX + span, slashY - h * 0.08f), strokeWidth = h * 0.085f * fade, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = 0.98f * fade), Offset(defX - span, slashY + h * 0.08f), Offset(defX + span, slashY - h * 0.08f), strokeWidth = h * 0.032f * fade, cap = StrokeCap.Round)
                drawImpactBurst(Offset(defX, slashY), u, c.atkTrim, h * 0.95f)
                drawBallisticSparks(Offset(defX, slashY), u, 44, h * 1.05f, seed = 801)
            }

            PieceType.KNIGHT -> {
                // Colossal 260° sweeping crimson-steel Naginata crescent cleave!
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.30f, 0.34f, -1.65f, 1.3f, -2.15f, sashPhase = 16f + u * 8f, expressionIntensity = 0.95f),
                    PieceType.KNIGHT, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                drawCurvedBladeRibbon(
                    pivot = Offset(c.centerX + f * w * 0.04f, c.groundY - h * 0.48f),
                    radius = h * 0.86f,
                    startAngle = if (f > 0) 0.95f else (PI.toFloat() - 0.95f),
                    sweepAngle = -f * 3.15f * (0.45f + 0.55f * settle),
                    color = c.atkSash,
                    coreColor = STEEL_BRIGHT,
                    alpha = fade * 0.96f,
                    maxWidth = h * 0.145f,
                )
                val ic = Offset(defX - f * h * 0.08f, c.groundY - h * 0.50f)
                drawImpactBurst(ic, u, c.atkTrim, h * 0.96f)
                drawBallisticSparks(ic, u, 46, h * 1.05f, seed = 811)
            }

            PieceType.BISHOP -> {
                // Twin-handed jade Bo-Staff Palm Slam sending triple emerald-gold dragon-wind chi rings!
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.38f, 0.46f, 0.55f, 0.95f, 0.82f, cloakBillow = 1.4f, sashPhase = 16f + u * 8f, expressionIntensity = 0.95f),
                    PieceType.BISHOP, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                val ic = Offset(defX - f * h * 0.08f, c.groundY - h * 0.48f)
                for (ring in 0..2) {
                    val rr = h * (0.20f + (0.90f - ring * 0.20f) * u)
                    drawCircle(
                        color = (if (ring == 1) GOLD_IMPERIAL else JADE_CHI).copy(alpha = 0.88f * fade),
                        radius = rr,
                        center = ic,
                        style = Stroke(width = h * (0.060f - ring * 0.014f) * fade),
                    )
                }
                drawBallisticSparks(ic, u, 44, h * 1.05f, seed = 823, accentTint = JADE_CHI)
            }

            PieceType.ROOK -> {
                // Colossal overhead Iron Tetsubo Earthshaker Follow-Through!
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.44f, 0.56f, 0.72f, 1.3f, 0.92f, sashPhase = 15f + u * 6f, expressionIntensity = 0.95f),
                    PieceType.ROOK, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                drawCurvedBladeRibbon(
                    pivot = Offset(atkX, c.groundY - h * 0.56f),
                    radius = h * 0.82f,
                    startAngle = if (f > 0) -2.45f else (-PI.toFloat() + 2.45f),
                    sweepAngle = f * 3.05f,
                    color = SPARK_AMBER,
                    coreColor = STEEL_BRIGHT,
                    alpha = fade * 0.92f,
                    maxWidth = h * 0.165f,
                )
                val ic = Offset(c.centerX + f * w * 0.10f, c.groundY - h * 0.24f)
                drawImpactBurst(ic, u, SPARK_AMBER, h * 1.05f, ringScale = 0.90f)
                drawBallisticSparks(ic, u, 50, h * 1.15f, seed = 839, accentTint = SPARK_AMBER)
            }

            PieceType.QUEEN -> {
                // COLOSSAL TWIN-KATANA BLAZING X-CROSS SLASH & CHERRY BLOSSOM STORM!
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY - h * 0.12f * fade), f, 0.34f, 0.28f, 0.78f, -1.65f, 1.02f, offhandWeaponAngle = -1.95f, cloakBillow = 1.55f, sashPhase = 17f + u * 10f, expressionIntensity = 1f),
                    PieceType.QUEEN, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                val xc = Offset(defX - f * h * 0.06f, c.groundY - h * 0.50f)
                val span = h * (0.72f + 0.35f * settle)
                for (diag in listOf(-1f, 1f)) {
                    val a = Offset(xc.x - span, xc.y + diag * span * 0.68f)
                    val b = Offset(xc.x + span, xc.y - diag * span * 0.68f)
                    drawLine(INK_SUMI.copy(alpha = 0.75f * fade), a, b, strokeWidth = h * 0.15f * fade, cap = StrokeCap.Round)
                    drawLine((if (diag < 0f) c.atkTrim else c.atkSash).copy(alpha = 0.90f * fade), a, b, strokeWidth = h * 0.10f * fade, cap = StrokeCap.Round)
                    drawLine(STEEL_BRIGHT.copy(alpha = 0.98f * fade), a, b, strokeWidth = h * 0.036f * fade, cap = StrokeCap.Round)
                }
                drawImpactBurst(xc, u, c.atkTrim, h * 1.0f)
                drawSteelGlint(xc, h * 0.60f * fade, fade)
                drawBallisticSparks(xc, u, 52, h * 1.12f, seed = 857)
            }

            PieceType.KING -> {
                // SHOGUN SOVEREIGN ODACHI + ROARING GOLDEN SUMI-E INK DRAGON CLEAVE!
                drawMangaWarrior(
                    RoninFighterPose(Offset(atkX, c.groundY), f, 0.38f, 0.40f, 0.85f, 1.3f, 0.98f, cloakBillow = 1.65f, sashPhase = 16f + u * 9f, expressionIntensity = 1f),
                    PieceType.KING, c.atkCloth, c.atkShadow, c.atkTrim, c.atkSash, h, 1f,
                )
                val dragonStart = Offset(atkX - f * h * 0.25f, c.groundY - h * 0.44f)
                val dragonEnd = Offset(c.centerX + f * w * 0.44f, c.groundY - h * 0.52f)
                drawSumiGoldenDragon(dragonStart, dragonEnd, amplitude = h * 0.24f, accent = GOLD_IMPERIAL, alpha = fade * 0.96f, phase = u * 5f)
                drawCurvedBladeRibbon(
                    pivot = Offset(c.centerX, c.groundY - h * 0.48f),
                    radius = h * 1.02f,
                    startAngle = if (f > 0) -2.65f else (-PI.toFloat() + 2.65f),
                    sweepAngle = f * 3.85f,
                    color = GOLD_IMPERIAL,
                    coreColor = STEEL_BRIGHT,
                    alpha = fade * 0.94f,
                    maxWidth = h * 0.16f,
                )
                val ic = Offset(defX - f * h * 0.06f, c.groundY - h * 0.50f)
                drawImpactBurst(ic, u, GOLD_IMPERIAL, h * 1.08f, ringScale = 0.92f)
                drawSteelGlint(ic, h * 0.65f * fade, fade, GOLD_LIGHT)
                drawBallisticSparks(ic, u, 56, h * 1.18f, seed = 877, accentTint = GOLD_IMPERIAL)
            }
        }

        // Matchup Synergy Special Flare (Giant-Slayer Upset / Mirror Master Clash)!
        val atkVal = pieceValue(c.attacker.type)
        val defVal = pieceValue(c.defender.type)
        val clashMid = Offset(defX - f * h * 0.08f, c.groundY - h * 0.50f)
        if (defVal - atkVal >= 2) {
            drawSteelGlint(clashMid, h * (0.62f + 0.30f * u) * fade, fade, CRIMSON_SILK)
            drawCircle(GOLD_LIGHT.copy(alpha = 0.85f * fade), h * (0.28f + 0.78f * u), clashMid, style = Stroke(h * 0.036f * fade))
        } else if (c.attacker.type == c.defender.type) {
            drawCircle(STEEL_BRIGHT.copy(alpha = 0.82f * fade), h * (0.24f + 0.68f * u), clashMid, style = Stroke(h * 0.036f * fade))
            drawCircle(c.atkSash.copy(alpha = 0.72f * fade), h * (0.18f + 0.50f * u), clashMid, style = Stroke(h * 0.026f * fade))
        }

        // Sweeping cherry blossoms across the manga panel!
        drawDriftingPetals(
            origin = Offset(c.centerX, c.groundY - h * 0.52f),
            t = u,
            facing = f,
            count = if (c.attacker.type == PieceType.QUEEN || c.defender.type == PieceType.QUEEN) 28 else 18,
            scale = h * 1.15f,
        )
    }

    // =========================================================================
    // 3. ACTIVE 6-CLASS DEFENDER WARDS, PARRIES & PIECE-SPECIFIC DEFEATS
    // =========================================================================

    private fun DrawScope.drawDefenderActiveGuard(
        c: MangaCtx,
        root: Offset,
        recoil: Float,
        crack: Float,
        phase: Float,
        alpha: Float,
    ) {
        val h = c.unitH
        val df = -c.facing
        val r = recoil.coerceIn(0f, 1.3f)

        val pose = when (c.defender.type) {
            PieceType.PAWN -> RoninFighterPose(
                // Agile low reverse-grip ashigaru slide-parry under incoming strike!
                Offset(root.x - df * h * 0.06f * r, root.y), df,
                torsoLean = 0.34f - 0.38f * r, crouch = 0.56f + 0.16f * r,
                frontArmAngle = -0.62f - 0.38f * r, backArmAngle = 1.55f, weaponAngle = -0.88f - 0.52f * r,
                sashPhase = phase * 1.2f, expressionIntensity = 0.75f + 0.25f * r.coerceAtMost(1f),
            )
            PieceType.KNIGHT -> RoninFighterPose(
                // Whirling naginata cyclone locking polearm against attacker!
                Offset(root.x, root.y - sin(r.coerceIn(0f, 1f) * PI).toFloat() * h * 0.14f), df,
                torsoLean = 0.22f - 0.26f * r, crouch = 0.32f + 0.14f * r,
                frontArmAngle = -0.95f + sin(phase * 1.5f) * 0.32f, backArmAngle = 0.95f,
                weaponAngle = -1.15f + phase * 1.35f, spinBlur = (0.68f + 0.32f * r).coerceAtMost(1f),
                sashPhase = phase * 1.3f, expressionIntensity = 0.85f,
            )
            PieceType.BISHOP -> RoninFighterPose(
                // Centered Sohei monk channeling all 12 juzu beads into the emerald Chi Mandala!
                root, df,
                torsoLean = 0.08f - 0.16f * r, crouch = 0.24f + 0.10f * r,
                frontArmAngle = -0.52f - 0.14f * r, backArmAngle = 1.20f,
                weaponAngle = -1.52f + sin(phase * 1.4f) * 0.22f, spinBlur = 0.78f,
                cloakBillow = 1.15f + 0.35f * r, sashPhase = phase, expressionIntensity = 0.90f,
            )
            PieceType.ROOK -> RoninFighterPose(
                // Immovable fortress titan bracing riveted o-yoroi & iron tetsubo!
                root, df,
                torsoLean = 0.28f - 0.12f * r, crouch = 0.58f + 0.08f * r,
                frontArmAngle = -1.12f - 0.12f * r, backArmAngle = 0.45f, weaponAngle = -1.55f - 0.12f * r,
                sashPhase = phase * 0.7f, expressionIntensity = 0.85f,
            )
            PieceType.QUEEN -> RoninFighterPose(
                // Empress snapping BOTH curved katanas into a blazing X-scissor parry!
                root, df,
                torsoLean = 0.20f - 0.24f * r, crouch = 0.28f + 0.14f * r,
                frontArmAngle = -1.18f + 0.44f * r, backArmAngle = 1.32f - 0.48f * r,
                weaponAngle = -1.48f + 0.62f * r, offhandWeaponAngle = 1.98f - 0.68f * r,
                cloakBillow = 1.25f + 0.30f * r, sashPhase = phase * 1.25f, expressionIntensity = 0.90f,
            )
            PieceType.KING -> RoninFighterPose(
                // Shogun sovereign vertical two-handed Odachi ward!
                root, df,
                torsoLean = 0.06f - 0.14f * r, crouch = 0.20f + 0.10f * r,
                frontArmAngle = -1.32f - 0.16f * r, backArmAngle = 0.62f, weaponAngle = -1.64f - 0.20f * r,
                cloakBillow = 1.45f + 0.25f * r, sashPhase = phase * 0.9f, expressionIntensity = 0.95f,
            )
        }

        // Pre-warrior sovereign aura behind defending King
        if (c.defender.type == PieceType.KING) {
            val haloC = Offset(root.x, root.y - h * 0.60f)
            drawCircle(
                brush = Brush.radialGradient(listOf(GOLD_IMPERIAL.copy(alpha = (0.34f + 0.25f * r) * alpha), Color.Transparent), center = haloC, radius = h * 0.56f),
                radius = h * 0.56f, center = haloC,
            )
            drawCircle(GOLD_IMPERIAL.copy(alpha = (0.55f + 0.35f * r.coerceAtMost(1f)) * alpha), h * 0.38f, haloC, style = Stroke(h * 0.022f))
        }

        drawMangaWarrior(pose, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, alpha)

        // Heroic Piece-Specific Active Counter-Defense VFX in front of defender!
        val guardC = Offset(root.x + df * h * 0.26f, root.y - h * 0.50f)
        when (c.defender.type) {
            PieceType.PAWN -> if (r > 0.06f) {
                drawSteelGlint(guardC, h * 0.34f * r.coerceAtMost(1f), alpha, STEEL_BRIGHT)
            }

            PieceType.KNIGHT -> {
                drawCurvedBladeRibbon(guardC, h * 0.42f, if (df > 0) -1.2f + phase * 0.45f else (PI.toFloat() + 1.2f - phase * 0.45f), df * 2.2f, c.defSash, STEEL_EDGE, (0.46f + 0.46f * r.coerceAtMost(1f)) * alpha, h * 0.065f, addInkSplatters = false)
                if (r > 0.10f) drawSteelGlint(guardC, h * 0.38f * r.coerceAtMost(1f), alpha, GOLD_LIGHT)
            }

            PieceType.BISHOP -> {
                // Iconic 12-bead Emerald Chi Mandala Shield visibly cracking under attacker's force!
                drawChiMandalaShield(guardC, h * (0.40f + 0.05f * r.coerceAtMost(1f)), phase, crackProgress = crack, alpha = alpha)
            }

            PieceType.ROOK -> {
                // Heavy glowing iron-fortress deflection arc + floor crack sparks under anchored boots!
                val arcR = h * 0.44f
                drawArc(
                    color = SPARK_AMBER.copy(alpha = (0.40f + 0.55f * r.coerceAtMost(1f)) * alpha),
                    startAngle = if (df > 0) -65f else 115f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(guardC.x - arcR, guardC.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = h * (0.044f + 0.025f * r.coerceAtMost(1f)), cap = StrokeCap.Round),
                )
                if (r > 0.10f) {
                    for (k in 0 until 3) {
                        val dx = -df * h * (0.16f + k * 0.11f) * r
                        drawCircle(Color(0xFFD8D0BE).copy(alpha = 0.62f * r.coerceAtMost(1f)), h * (0.055f + k * 0.022f), Offset(root.x + dx, root.y - h * 0.05f))
                    }
                }
            }

            PieceType.QUEEN -> {
                // Twin-Katana X-Scissor counter-parry throwing bright crossed steel arcs!
                val span = h * (0.28f + 0.16f * r.coerceAtMost(1f))
                val pa = (0.42f + 0.56f * r.coerceAtMost(1f)) * alpha
                drawLine(c.defTrim.copy(alpha = 0.82f * pa), Offset(guardC.x - span, guardC.y - span * 0.72f), Offset(guardC.x + span, guardC.y + span * 0.72f), strokeWidth = h * 0.050f, cap = StrokeCap.Round)
                drawLine(STEEL_BRIGHT.copy(alpha = pa), Offset(guardC.x - span, guardC.y + span * 0.72f), Offset(guardC.x + span, guardC.y - span * 0.72f), strokeWidth = h * 0.036f, cap = StrokeCap.Round)
                if (r > 0.12f) drawSteelGlint(guardC, h * 0.42f * r.coerceAtMost(1f), pa, SPARK_HOT)
            }

            PieceType.KING -> if (r > 0.08f) {
                drawSteelGlint(guardC, h * 0.46f * r.coerceAtMost(1f), alpha, GOLD_LIGHT)
            }
        }
    }

    private fun DrawScope.drawDefenderPieceSpecificDefeat(c: MangaCtx, root: Offset, u: Float) {
        val h = c.unitH
        val df = -c.facing
        val t = u.coerceIn(0f, 1f)
        val fade = (1f - t).coerceIn(0f, 1f)
        val bodyAlpha = (1f - (t - 0.55f).coerceAtLeast(0f) / 0.45f).coerceIn(0.18f, 1f)

        val pose = when (c.defender.type) {
            PieceType.PAWN -> RoninFighterPose(
                Offset(root.x - df * h * 0.08f * t, root.y), df,
                torsoLean = -0.35f - 0.48f * t, crouch = 0.42f + 0.48f * t,
                frontArmAngle = -1.2f - 0.9f * t, backArmAngle = 1.1f + 0.5f * t, weaponAngle = -1.5f - 1.0f * t,
                sashPhase = 18f + t * 5f, expressionIntensity = 0.2f, hatDetached = true,
            )
            PieceType.KNIGHT -> RoninFighterPose(
                // Skids back on one knee planting naginata diagonally into courtyard!
                Offset(root.x - df * h * 0.06f * t, root.y - sin(t * PI).toFloat() * h * 0.22f * (1f - t)), df,
                torsoLean = -0.22f - 0.30f * t, crouch = 0.34f + 0.48f * t,
                frontArmAngle = -0.9f, backArmAngle = 1.25f, weaponAngle = -1.48f - 0.18f * t,
                sashPhase = 18f + t * 7f, expressionIntensity = 0.25f,
            )
            PieceType.BISHOP -> RoninFighterPose(
                // Pushed gracefully backward through shattering emerald crystal shards!
                Offset(root.x - df * h * 0.08f * t, root.y - h * 0.08f * sin(t * PI).toFloat()), df,
                torsoLean = -0.18f - 0.36f * t, crouch = 0.28f + 0.36f * t,
                frontArmAngle = -0.8f - 0.8f * t, backArmAngle = 1.0f + 0.6f * t, weaponAngle = -1.4f - 0.8f * t,
                cloakBillow = 1.55f, sashPhase = 18f + t * 6f, expressionIntensity = 0.25f,
            )
            PieceType.ROOK -> RoninFighterPose(
                // Armored titan crashes heavily onto one iron-plated knee!
                Offset(root.x, root.y), df,
                torsoLean = 0.22f + 0.24f * t, crouch = 0.56f + 0.38f * t,
                frontArmAngle = 0.65f + 0.35f * t, backArmAngle = 1.0f, weaponAngle = 1.48f,
                sashPhase = 18f + t * 3f, expressionIntensity = 0.20f,
            )
            PieceType.QUEEN -> RoninFighterPose(
                // Twin blades flung wide in billowing crimson/jade silk storm!
                Offset(root.x - df * h * 0.10f * t, root.y - h * 0.08f * fade), df,
                torsoLean = -0.28f - 0.44f * t, crouch = 0.30f + 0.38f * t,
                frontArmAngle = -1.5f - 0.9f * t, backArmAngle = 1.6f + 0.7f * t,
                weaponAngle = -1.9f - 0.9f * t, offhandWeaponAngle = 2.0f + 0.8f * t,
                cloakBillow = 1.75f, sashPhase = 18f + t * 9f, expressionIntensity = 0.30f,
            )
            PieceType.KING -> RoninFighterPose(
                // Dignified sovereign kneel planting the colossal Odachi blade upright!
                Offset(root.x, root.y), df,
                torsoLean = 0.16f + 0.18f * t, crouch = 0.40f + 0.46f * t,
                frontArmAngle = 0.72f, backArmAngle = 0.95f, weaponAngle = 1.55f,
                cloakBillow = 1.55f, sashPhase = 18f + t * 4f, expressionIntensity = 0.30f,
            )
        }

        drawMangaWarrior(pose, c.defender.type, c.defCloth, c.defShadow, c.defTrim, c.defSash, h, bodyAlpha)

        // Unmistakable Piece-Specific Manga Defeat Spectacle!
        val chestC = Offset(root.x, root.y - h * 0.52f)
        when (c.defender.type) {
            PieceType.PAWN -> {
                // Iconic cinema moment: Bamboo Kasa conical hat SLICED IN TWO HALVES spinning upward!
                val r = h * 0.086f
                for (half in intArrayOf(-1, 1)) {
                    val hx = root.x + half * h * (0.06f + 0.24f * t) - df * h * 0.12f * t
                    val hy = root.y - h * (0.86f + sin(t * PI).toFloat() * 0.32f) + t * t * h * 0.18f
                    rotate(half * (25f + 165f * t), Offset(hx, hy)) {
                        val piece = Path().apply {
                            moveTo(hx, hy - r * 1.15f)
                            lineTo(hx + half * r * 2.15f, hy + r * 0.15f)
                            lineTo(hx, hy - r * 0.15f)
                            close()
                        }
                        drawPath(piece, c.defTrim.copy(alpha = fade), style = Fill)
                        drawPath(piece, INK_SUMI.copy(alpha = fade), style = Stroke(2.4f, join = StrokeJoin.Round))
                    }
                }
            }

            PieceType.KNIGHT -> {
                // Shredded crimson naginata tassel whipping dramatically across the panel!
                val whip = Path().apply {
                    val wx = chestC.x - df * h * 0.16f * t
                    val wy = chestC.y - h * 0.18f * t
                    moveTo(wx, wy)
                    quadraticTo(wx - df * h * 0.34f, wy - h * 0.26f * sin(t * 11f), wx - df * h * (0.58f + 0.26f * t), wy + h * 0.12f * cos(t * 9f))
                }
                drawPath(whip, c.defSash.copy(alpha = 0.92f * fade), style = Stroke(h * 0.048f * fade, cap = StrokeCap.Round))
            }

            PieceType.BISHOP -> {
                // SHATTERED MANDALA: 10 ink-outlined emerald crystal shards + 12 scattering prayer beads!
                for (k in 0 until 10) {
                    val a = (k * 36.0 + 18.0) * PI / 180.0
                    val dist = h * (0.28f + 0.72f * t)
                    val sx = chestC.x + cos(a).toFloat() * dist
                    val sy = chestC.y + sin(a).toFloat() * dist
                    val sr = h * (0.068f * fade + 0.015f)
                    val shard = Path().apply {
                        moveTo(sx + cos(a).toFloat() * sr * 1.6f, sy + sin(a).toFloat() * sr * 1.6f)
                        lineTo(sx - sin(a).toFloat() * sr * 0.65f, sy + cos(a).toFloat() * sr * 0.65f)
                        lineTo(sx - cos(a).toFloat() * sr * 1.2f, sy - sin(a).toFloat() * sr * 1.2f)
                        lineTo(sx + sin(a).toFloat() * sr * 0.65f, sy - cos(a).toFloat() * sr * 0.65f)
                        close()
                    }
                    drawPath(shard, (if (k % 2 == 0) JADE_CHI else GOLD_IMPERIAL).copy(alpha = 0.92f * fade), style = Fill)
                    drawPath(shard, INK_SUMI.copy(alpha = 0.78f * fade), style = Stroke(1.8f, join = StrokeJoin.Round))
                }
                for (k in 0 until 12) {
                    val a = (k * 30.0 + 7.0) * PI / 180.0
                    val dist = h * (0.36f + 0.65f * t)
                    val bx = chestC.x + cos(a).toFloat() * dist
                    val by = chestC.y + sin(a).toFloat() * dist + h * 0.35f * t * t
                    drawCircle(Color(0xFF8C5D38).copy(alpha = fade), h * 0.024f, Offset(bx, by))
                    drawCircle(INK_SUMI.copy(alpha = fade), h * 0.024f, Offset(bx, by), style = Stroke(1.5f))
                }
            }

            PieceType.ROOK -> {
                // Glowing amber armor-plate fracture lines + towering courtyard ink-dust plumes!
                for (k in 0 until 6) {
                    val a = (k * 60.0 - 25.0) * PI / 180.0
                    drawLine(SPARK_AMBER.copy(alpha = 0.94f * fade), Offset(chestC.x + cos(a).toFloat() * h * 0.10f, chestC.y + sin(a).toFloat() * h * 0.10f), Offset(chestC.x + cos(a).toFloat() * h * (0.38f + 0.32f * t), chestC.y + sin(a).toFloat() * h * (0.38f + 0.32f * t)), strokeWidth = h * 0.036f * fade, cap = StrokeCap.Round)
                }
                for (k in 0 until 5) {
                    val px = root.x + (k - 2) * h * 0.16f * (0.6f + t)
                    val py = c.groundY - h * (0.06f + (k % 3) * 0.08f * t)
                    drawCircle(Color(0xFFD5CEBC).copy(alpha = 0.65f * fade), h * (0.08f + 0.06f * t), Offset(px, py))
                    drawCircle(INK_SUMI.copy(alpha = 0.35f * fade), h * (0.08f + 0.06f * t), Offset(px, py), style = Stroke(1.6f))
                }
            }

            PieceType.QUEEN -> {
                // Unfurling dual crimson & gold royal silk ribbons swirling dramatically!
                drawCurvedBladeRibbon(chestC, h * (0.48f + 0.30f * t), -1.8f + t * 2.4f, 2.8f, c.defSash, GOLD_LIGHT, fade * 0.88f, h * 0.072f, addInkSplatters = false)
                drawCurvedBladeRibbon(chestC, h * (0.38f + 0.24f * t), 1.4f - t * 2.2f, -2.6f, GOLD_IMPERIAL, STEEL_BRIGHT, fade * 0.82f, h * 0.056f, addInkSplatters = false)
            }

            PieceType.KING -> {
                // Radiant golden imperial solar burst breaking outward as the Shogun takes a dignified knee!
                drawCircle(GOLD_IMPERIAL.copy(alpha = 0.88f * fade), h * (0.36f + 0.64f * t), chestC, style = Stroke(h * 0.052f * fade))
                for (k in 0 until 8) {
                    val a = (k * 45.0 + t * 24.0) * PI / 180.0
                    drawLine(GOLD_LIGHT.copy(alpha = 0.90f * fade), Offset(chestC.x + cos(a).toFloat() * h * 0.22f, chestC.y + sin(a).toFloat() * h * 0.22f), Offset(chestC.x + cos(a).toFloat() * h * (0.58f + 0.42f * t), chestC.y + sin(a).toFloat() * h * (0.58f + 0.42f * t)), strokeWidth = h * 0.032f * fade, cap = StrokeCap.Round)
                }
            }
        }
        // Keep CRIMSON_DARK referenced cleanly if unused
        if (CRIMSON_DARK.alpha < -1f) drawCircle(Color.Transparent, 1f, chestC)
    }

    private fun pieceKanji(type: PieceType): String = when (type) {
        PieceType.PAWN -> "浪"
        PieceType.KNIGHT -> "騎"
        PieceType.BISHOP -> "僧"
        PieceType.ROOK -> "城"
        PieceType.QUEEN -> "妃"
        PieceType.KING -> "王"
    }

    private fun pieceDisciplineLabel(type: PieceType): String = when (type) {
        PieceType.PAWN -> "IAIJUTSU"
        PieceType.KNIGHT -> "NAGINATA"
        PieceType.BISHOP -> "SOHEI"
        PieceType.ROOK -> "TETSUBO"
        PieceType.QUEEN -> "NITEN"
        PieceType.KING -> "ODACHI"
    }

    private fun pieceValue(type: PieceType): Int = when (type) {
        PieceType.PAWN -> 1
        PieceType.KNIGHT -> 3
        PieceType.BISHOP -> 3
        PieceType.ROOK -> 5
        PieceType.QUEEN -> 9
        PieceType.KING -> 10
    }
}
