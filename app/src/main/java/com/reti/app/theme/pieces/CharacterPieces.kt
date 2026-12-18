package com.reti.app.theme.pieces

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.reti.app.chess.PieceType
import com.reti.app.theme.FableExpression

/**
 * Character & collector-ornate piece families:
 * - [drawFableStorybook]: Warm expressive wooden storybook pieces for younger kids (reacting in comic scuffles).
 * - [drawRoninImperialFiligree]: Inspired by House of Staunton's Imperial Collector Series fused with
 *   sunlit samurai filigree — featuring a fierce low-profile Imperial Knight (Camaratta-style downturned
 *   head & cascading carved mane), gilded broad collars, open-mitered jeweled Bishop, and imperial crowns.
 */
internal object CharacterPieces {

    fun DrawScope.drawFableStorybook(
        type: PieceType,
        c: PieceColors,
        alpha: Float,
        expr: FableExpression,
    ) {
        val sw = 2.8f
        val cheekColor = if (c.isWhite) Color(0xFFF2A594) else Color(0xFFE68A8A)
        val eyeColor = if (c.isWhite) Color(0xFF2B2219) else Color(0xFFFFF8E8)
        val sparkleColor = if (c.isWhite) Color.White else Color(0xFF232B3D)

        fun drawCuteFace(cx: Float, cy: Float, eyeSpacing: Float = 7.5f, eyeRadius: Float = 2.9f) {
            drawCircle(cheekColor.copy(alpha = 0.55f * alpha), radius = 3.2f, center = Offset(cx - eyeSpacing - 2.8f, cy + 3.5f))
            drawCircle(cheekColor.copy(alpha = 0.55f * alpha), radius = 3.2f, center = Offset(cx + eyeSpacing + 2.8f, cy + 3.5f))

            when (expr) {
                FableExpression.DAZED -> {
                    for (ex in listOf(cx - eyeSpacing, cx + eyeSpacing)) {
                        drawLine(eyeColor.copy(alpha = alpha), Offset(ex - 2.7f, cy - 2.7f), Offset(ex + 2.7f, cy + 2.7f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                        drawLine(eyeColor.copy(alpha = alpha), Offset(ex + 2.7f, cy - 2.7f), Offset(ex - 2.7f, cy + 2.7f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    }
                    drawCircle(eyeColor.copy(alpha = alpha), radius = 2.4f, center = Offset(cx, cy + 5.8f), style = Stroke(2.0f))
                }
                FableExpression.CHARGING -> {
                    for (ex in listOf(cx - eyeSpacing, cx + eyeSpacing)) {
                        drawCircle(eyeColor.copy(alpha = alpha), radius = eyeRadius, center = Offset(ex, cy))
                        drawCircle(sparkleColor.copy(alpha = alpha), radius = eyeRadius * 0.38f, center = Offset(ex - 0.8f, cy - 0.9f))
                    }
                    drawLine(eyeColor.copy(alpha = alpha), Offset(cx - eyeSpacing - 3f, cy - 5.2f), Offset(cx - eyeSpacing + 3f, cy - 3.0f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    drawLine(eyeColor.copy(alpha = alpha), Offset(cx + eyeSpacing + 3f, cy - 5.2f), Offset(cx + eyeSpacing - 3f, cy - 3.0f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    val mouth = Path().apply { moveTo(cx - 4f, cy + 5f); quadraticTo(cx, cy + 7.5f, cx + 4f, cy + 5f) }
                    drawPath(mouth, eyeColor.copy(alpha = alpha), style = Stroke(2.0f, cap = StrokeCap.Round))
                }
                FableExpression.NORMAL -> {
                    for (ex in listOf(cx - eyeSpacing, cx + eyeSpacing)) {
                        drawCircle(eyeColor.copy(alpha = alpha), radius = eyeRadius, center = Offset(ex, cy))
                        drawCircle(sparkleColor.copy(alpha = alpha), radius = eyeRadius * 0.4f, center = Offset(ex - 0.8f, cy - 0.9f))
                    }
                    val smile = Path().apply { moveTo(cx - 4f, cy + 4.4f); quadraticTo(cx, cy + 8.0f, cx + 4f, cy + 4.4f) }
                    drawPath(smile, eyeColor.copy(alpha = alpha), style = Stroke(2.0f, cap = StrokeCap.Round))
                }
            }
        }

        when (type) {
            PieceType.PAWN -> {
                val body = Path().apply {
                    moveTo(31f, 83f); cubicTo(29f, 65f, 34f, 54f, 40f, 50f)
                    lineTo(60f, 50f); cubicTo(66f, 54f, 71f, 65f, 69f, 83f); close()
                }
                fillAndStroke(body, c, alpha, sw)
                drawRoundRect(c.detail.copy(alpha = alpha), Offset(37f, 49f), Size(26f, 6f), CornerRadius(3f, 3f))
                drawCircle(c.fill.copy(alpha = alpha), radius = 16.5f, center = Offset(50f, 36f))
                drawCircle(c.stroke.copy(alpha = alpha), radius = 16.5f, center = Offset(50f, 36f), style = Stroke(sw))
                drawCircle(c.detail.copy(alpha = alpha), radius = 4.2f, center = Offset(50f, 18f))
                drawCuteFace(50f, 36f, eyeSpacing = 6.5f, eyeRadius = 2.6f)
            }

            PieceType.ROOK -> {
                val tower = Path().apply {
                    moveTo(26f, 22f); lineTo(37f, 22f); lineTo(37f, 30f); lineTo(44.5f, 30f); lineTo(44.5f, 22f)
                    lineTo(55.5f, 22f); lineTo(55.5f, 30f); lineTo(63f, 30f); lineTo(63f, 22f); lineTo(74f, 22f)
                    lineTo(74f, 39f); lineTo(70f, 43f); lineTo(73f, 83f); lineTo(27f, 83f)
                    lineTo(30f, 43f); lineTo(26f, 39f); close()
                }
                fillAndStroke(tower, c, alpha, sw)
                val door = Path().apply {
                    moveTo(43f, 83f); lineTo(43f, 72f); cubicTo(43f, 66f, 57f, 66f, 57f, 72f); lineTo(57f, 83f); close()
                }
                drawPath(door, c.detail.copy(alpha = 0.85f * alpha), style = Fill)
                drawPath(door, c.stroke.copy(alpha = alpha), style = Stroke(2.0f))
                drawCuteFace(50f, 51f, eyeSpacing = 8.5f, eyeRadius = 2.9f)
            }

            PieceType.KNIGHT -> {
                val pony = Path().apply {
                    moveTo(29f, 83f); cubicTo(29f, 66f, 38f, 57f, 41f, 50f)
                    cubicTo(32f, 54f, 22f, 51f, 21f, 42f); cubicTo(20f, 34f, 28f, 26f, 38f, 23f)
                    lineTo(42f, 13f); quadraticTo(49f, 15f, 52f, 22f); lineTo(59f, 15f); lineTo(62f, 25f)
                    cubicTo(74f, 33f, 77f, 55f, 72f, 83f); close()
                }
                fillAndStroke(pony, c, alpha, sw)
                for (pt in listOf(Offset(64f, 34f), Offset(67f, 45f), Offset(67f, 57f))) {
                    drawCircle(c.detail.copy(alpha = alpha), radius = 5.0f, center = pt)
                }
                drawCircle(cheekColor.copy(alpha = 0.6f * alpha), radius = 3.5f, center = Offset(34f, 41f))
                if (expr == FableExpression.DAZED) {
                    drawLine(eyeColor.copy(alpha = alpha), Offset(37f, 31f), Offset(43f, 37f), strokeWidth = 2.3f, cap = StrokeCap.Round)
                    drawLine(eyeColor.copy(alpha = alpha), Offset(43f, 31f), Offset(37f, 37f), strokeWidth = 2.3f, cap = StrokeCap.Round)
                } else {
                    drawCircle(eyeColor.copy(alpha = alpha), radius = 3.3f, center = Offset(40f, 34f))
                    drawCircle(sparkleColor.copy(alpha = alpha), radius = 1.3f, center = Offset(39f, 33f))
                    if (expr == FableExpression.CHARGING) {
                        drawLine(eyeColor.copy(alpha = alpha), Offset(35f, 28.5f), Offset(44f, 31f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                    }
                }
                drawCircle(c.stroke.copy(alpha = 0.7f * alpha), radius = 1.6f, center = Offset(26.5f, 41f))
            }

            PieceType.BISHOP -> {
                val robe = Path().apply {
                    moveTo(30f, 83f); cubicTo(31f, 65f, 36f, 54f, 42f, 50f)
                    lineTo(58f, 50f); cubicTo(64f, 54f, 69f, 65f, 70f, 83f); close()
                }
                fillAndStroke(robe, c, alpha, sw)
                drawCircle(c.fill.copy(alpha = alpha), radius = 14f, center = Offset(50f, 46f))
                drawCircle(c.stroke.copy(alpha = alpha), radius = 14f, center = Offset(50f, 46f), style = Stroke(sw))
                val hat = Path().apply {
                    moveTo(27f, 38f); quadraticTo(50f, 33f, 73f, 38f); lineTo(62f, 32f)
                    quadraticTo(59f, 18f, 52f, 11f); quadraticTo(42f, 19f, 37f, 32f); close()
                }
                drawPath(hat, c.detail.copy(alpha = alpha), style = Fill)
                drawPath(hat, c.stroke.copy(alpha = alpha), style = Stroke(2.4f, join = StrokeJoin.Round))
                drawCircle(c.fill.copy(alpha = alpha), radius = 2.8f, center = Offset(50f, 24f))
                drawCuteFace(50f, 48f, eyeSpacing = 6.2f, eyeRadius = 2.5f)
            }

            PieceType.QUEEN -> {
                val gown = Path().apply {
                    moveTo(26f, 83f); cubicTo(28f, 64f, 34f, 54f, 40f, 50f)
                    lineTo(60f, 50f); cubicTo(66f, 54f, 72f, 64f, 74f, 83f); close()
                }
                fillAndStroke(gown, c, alpha, sw)
                drawRoundRect(c.detail.copy(alpha = alpha), Offset(36f, 52f), Size(28f, 6f), CornerRadius(3f, 3f))
                drawCircle(c.fill.copy(alpha = alpha), radius = 15.5f, center = Offset(50f, 42f))
                drawCircle(c.stroke.copy(alpha = alpha), radius = 15.5f, center = Offset(50f, 42f), style = Stroke(sw))
                val tiara = Path().apply {
                    moveTo(33f, 30f); lineTo(35f, 17f); lineTo(43f, 24f); lineTo(50f, 13f)
                    lineTo(57f, 24f); lineTo(65f, 17f); lineTo(67f, 30f); close()
                }
                drawPath(tiara, c.detail.copy(alpha = alpha), style = Fill)
                drawPath(tiara, c.stroke.copy(alpha = alpha), style = Stroke(2.2f, join = StrokeJoin.Round))
                drawCircle(Color(0xFFE05A52).copy(alpha = alpha), radius = 2.7f, center = Offset(50f, 23f))
                drawCuteFace(50f, 43f, eyeSpacing = 6.8f, eyeRadius = 2.6f)
            }

            PieceType.KING -> {
                val cloak = Path().apply {
                    moveTo(25f, 83f); cubicTo(26f, 62f, 32f, 52f, 38f, 49f)
                    lineTo(62f, 49f); cubicTo(68f, 52f, 74f, 62f, 75f, 83f); close()
                }
                fillAndStroke(cloak, c, alpha, sw)
                drawRoundRect(c.detail.copy(alpha = alpha), Offset(35f, 51f), Size(30f, 6.5f), CornerRadius(3.2f, 3.2f))
                drawCircle(c.fill.copy(alpha = alpha), radius = 16.5f, center = Offset(50f, 42f))
                drawCircle(c.stroke.copy(alpha = alpha), radius = 16.5f, center = Offset(50f, 42f), style = Stroke(sw))
                val crown = Path().apply {
                    moveTo(33f, 29f); lineTo(31f, 17f); lineTo(42f, 22f); lineTo(50f, 14f)
                    lineTo(58f, 22f); lineTo(69f, 17f); lineTo(67f, 29f); close()
                }
                drawPath(crown, c.detail.copy(alpha = alpha), style = Fill)
                drawPath(crown, c.stroke.copy(alpha = alpha), style = Stroke(2.3f, join = StrokeJoin.Round))
                drawLine(c.stroke.copy(alpha = alpha), Offset(50f, 7.5f), Offset(50f, 15f), strokeWidth = 2.8f, cap = StrokeCap.Round)
                drawLine(c.stroke.copy(alpha = alpha), Offset(46f, 11f), Offset(54f, 11f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawCuteFace(50f, 43f, eyeSpacing = 7.2f, eyeRadius = 2.7f)
            }
        }
    }

    /**
     * House of Staunton Imperial Collector–inspired royal filigree chessmen for **Ronin**:
     * luxury turned collars, fierce downturned Imperial Knight with cascading mane & silk crest,
     * open-mitered jeweled Bishop, palace Rook, and gilded Imperial sovereign crowns.
     */
    fun DrawScope.drawRoninImperialFiligree(type: PieceType, c: PieceColors, alpha: Float) {
        val sw = 2.3f
        val gold = c.detail.copy(alpha = alpha)
        val sheen = (if (c.isWhite) Color.White else Color(0xFF9EAAC0))
            .copy(alpha = (if (c.isWhite) 0.58f else 0.25f) * alpha)
        val jewel = (if (c.isWhite) Color(0xFF28609A) else Color(0xFFC43A32)).copy(alpha = alpha)
        val silkCrest = (if (c.isWhite) Color(0xFFB9382C) else Color(0xFF2D6B4E)).copy(alpha = alpha)

        fun drawImperialPedestal(halfW: Float) {
            // Double beveled Imperial Staunton pedestal with gilded trim & inset crest gem
            val upper = Path().apply {
                moveTo(50f - halfW + 5f, 70.8f); lineTo(50f + halfW - 5f, 70.8f)
                lineTo(50f + halfW - 2f, 76.8f); lineTo(50f - halfW + 2f, 76.8f); close()
            }
            fillAndStroke(upper, c, alpha, 1.95f)
            val lower = Path().apply {
                moveTo(50f - halfW + 1f, 76.8f); lineTo(50f + halfW - 1f, 76.8f)
                lineTo(50f + halfW, 85.8f); lineTo(50f - halfW, 85.8f); close()
            }
            val lowerShade = Path().apply {
                moveTo(50f, 76.8f); lineTo(50f + halfW - 1f, 76.8f)
                lineTo(50f + halfW, 85.8f); lineTo(50f, 85.8f); close()
            }
            drawVolumetricBody(lower, lowerShade, c, alpha, 2.2f, shadeAlpha = 0.50f)
            drawLine(gold, Offset(50f - halfW + 5f, 81.4f), Offset(50f + halfW - 5f, 81.4f), strokeWidth = 2.0f, cap = StrokeCap.Round)
            drawCircle(jewel, radius = 2.1f, center = Offset(50f, 81.4f))
        }

        when (type) {
            PieceType.PAWN -> {
                // Imperial turned Pawn with gilded collar ring, kabuto-style silk crest & filigree shield
                val crest = Path().apply {
                    moveTo(50f, 13.5f); quadraticTo(60.5f, 14.5f, 62f, 24f); lineTo(54f, 22f); close()
                }
                drawPath(crest, silkCrest, style = Fill)
                drawPath(crest, c.stroke.copy(alpha = alpha), style = Stroke(1.65f, join = StrokeJoin.Round))

                val torso = Path().apply {
                    moveTo(41.5f, 42.5f); lineTo(58.5f, 42.5f)
                    cubicTo(60.5f, 53.5f, 66f, 63f, 69f, 71.2f)
                    lineTo(31f, 71.2f)
                    cubicTo(34f, 63f, 39.5f, 53.5f, 41.5f, 42.5f); close()
                }
                val shade = Path().apply {
                    moveTo(50.5f, 42.5f); lineTo(58.5f, 42.5f)
                    cubicTo(60.5f, 53.5f, 66f, 63f, 69f, 71.2f); lineTo(50.5f, 71.2f); close()
                }
                drawVolumetricBody(torso, shade, c, alpha, sw, shadeAlpha = 0.56f)
                // Turned Imperial double collar ring
                drawRoundRect(c.fill.copy(alpha = alpha), Offset(35.5f, 40f), Size(29f, 4.8f), CornerRadius(2.4f, 2.4f))
                drawRoundRect(c.stroke.copy(alpha = alpha), Offset(35.5f, 40f), Size(29f, 4.8f), CornerRadius(2.4f, 2.4f), style = Stroke(1.9f))
                drawLine(gold, Offset(37.5f, 42.4f), Offset(62.5f, 42.4f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                // Engraved filigree shield crest
                val shield = Path().apply {
                    moveTo(43.5f, 50f); lineTo(56.5f, 50f); lineTo(55.2f, 61.5f); lineTo(50f, 66.5f); lineTo(44.8f, 61.5f); close()
                }
                drawPath(shield, gold, style = Stroke(1.8f, join = StrokeJoin.Round))
                drawCircle(jewel, radius = 1.9f, center = Offset(50f, 56f))

                // Turned spherical helm with gold inlay
                drawCircle(c.fill.copy(alpha = alpha), radius = 11.8f, center = Offset(50f, 29.5f))
                drawArc(c.shade.copy(alpha = 0.50f * alpha), -55f, 145f, false, Offset(39.8f, 19.3f), Size(20.4f, 20.4f), style = Stroke(3.8f, cap = StrokeCap.Round))
                drawArc(sheen, 195f, 68f, false, Offset(41.2f, 20.7f), Size(17.6f, 17.6f), style = Stroke(2.2f, cap = StrokeCap.Round))
                drawCircle(c.stroke.copy(alpha = alpha), radius = 11.8f, center = Offset(50f, 29.5f), style = Stroke(sw))
                drawLine(gold, Offset(40.5f, 30f), Offset(59.5f, 30f), strokeWidth = 1.9f, cap = StrokeCap.Round)
                drawImperialPedestal(halfW = 24.5f)
            }

            PieceType.ROOK -> {
                // Imperial Collector short-turreted palace keep with gilded lancet arch & jewel
                val keep = Path().apply {
                    moveTo(25f, 17.5f); lineTo(35f, 17.5f); lineTo(35f, 26.5f)
                    lineTo(44.5f, 26.5f); lineTo(44.5f, 16f); lineTo(55.5f, 16f)
                    lineTo(55.5f, 26.5f); lineTo(65f, 26.5f); lineTo(65f, 17.5f)
                    lineTo(75f, 17.5f); lineTo(75f, 33.8f)
                    quadraticTo(69f, 38.2f, 64f, 40.8f)
                    lineTo(68f, 71.2f); lineTo(32f, 71.2f); lineTo(36f, 40.8f)
                    quadraticTo(31f, 38.2f, 25f, 33.8f); close()
                }
                val shade = Path().apply {
                    moveTo(50f, 16f); lineTo(55.5f, 16f); lineTo(55.5f, 26.5f); lineTo(65f, 26.5f); lineTo(65f, 17.5f)
                    lineTo(75f, 17.5f); lineTo(75f, 33.8f); quadraticTo(69f, 38.2f, 64f, 40.8f)
                    lineTo(68f, 71.2f); lineTo(50f, 71.2f); close()
                }
                drawVolumetricBody(keep, shade, c, alpha, sw, shadeAlpha = 0.56f)
                drawLine(gold, Offset(28f, 34f), Offset(72f, 34f), strokeWidth = 2.2f)
                drawLine(gold.copy(alpha = 0.85f * alpha), Offset(36f, 40.8f), Offset(64f, 40.8f), strokeWidth = 1.8f)
                val arch = Path().apply {
                    moveTo(43f, 67.5f); lineTo(43f, 54.5f)
                    quadraticTo(43f, 46.5f, 50f, 44f)
                    quadraticTo(57f, 46.5f, 57f, 54.5f)
                    lineTo(57f, 67.5f); close()
                }
                drawPath(arch, gold, style = Stroke(2.0f, join = StrokeJoin.Round))
                drawCircle(jewel, radius = 2.4f, center = Offset(50f, 52.5f))
                drawLine(sheen, Offset(39.5f, 45f), Offset(37.8f, 66f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                drawImperialPedestal(halfW = 28f)
            }

            PieceType.KNIGHT -> {
                // House of Staunton Imperial Collector Knight (Camaratta-inspired fierce downturned war-charger)
                // Flowing crimson/jade silk war-plume sweeping from the proud crest
                val plume = Path().apply {
                    moveTo(54f, 14f)
                    cubicTo(74f, 13f, 84f, 28f, 79f, 47f)
                    quadraticTo(72f, 37.5f, 65f, 35.5f)
                    close()
                }
                drawPath(plume, silkCrest, style = Fill)
                drawPath(plume, c.stroke.copy(alpha = alpha), style = Stroke(1.85f, join = StrokeJoin.Round))
                drawLine(gold, Offset(58.5f, 21f), Offset(74.5f, 36f), strokeWidth = 1.6f, cap = StrokeCap.Round)

                // Low-profile fierce Imperial Knight head — tucked chin, bold arched neck & cascading carved mane
                val horse = Path().apply {
                    moveTo(28.5f, 71.2f)
                    cubicTo(29.5f, 58f, 39.5f, 51f, 43.5f, 43.5f)
                    // Fierce tucked Imperial chin & sculpted jaw
                    cubicTo(37.5f, 48.5f, 30.5f, 51.5f, 25.5f, 49.5f)
                    cubicTo(20.5f, 47.5f, 19.5f, 41.5f, 23f, 35.5f)
                    cubicTo(26.5f, 29.5f, 33f, 23.5f, 41f, 19.5f)
                    // Swept-back fierce alert ears
                    lineTo(44.5f, 11.5f)
                    lineTo(50.5f, 17.5f)
                    lineTo(56.5f, 12.8f)
                    lineTo(59.5f, 21.5f)
                    // Bold layered flowing Imperial mane
                    cubicTo(71.5f, 27.5f, 76.5f, 45.5f, 71.5f, 71.2f)
                    close()
                }
                val shade = Path().apply {
                    moveTo(55f, 21f)
                    cubicTo(70.5f, 27.5f, 76.5f, 45.5f, 71.5f, 71.2f)
                    lineTo(56.5f, 71.2f)
                    cubicTo(61.5f, 51.5f, 61.5f, 34.5f, 55f, 21f)
                    close()
                }
                drawVolumetricBody(horse, shade, c, alpha, sw, shadeAlpha = 0.56f)

                // Gilded chamfron brow armor, sculpted Imperial flowing mane locks & ceremonial chest barding
                drawLine(gold, Offset(24.5f, 36.5f), Offset(44.5f, 25.5f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                val maneMain = Path().apply { moveTo(56f, 23f); cubicTo(66.5f, 32.5f, 68.5f, 49.5f, 63.5f, 67.5f) }
                drawPath(maneMain, gold, style = Stroke(2.25f, cap = StrokeCap.Round))
                for ((a, b) in listOf(
                    Offset(61.5f, 30f) to Offset(69.5f, 33.5f),
                    Offset(64.5f, 39.5f) to Offset(72.5f, 43f),
                    Offset(65f, 49.5f) to Offset(72.5f, 53f),
                    Offset(63.5f, 59f) to Offset(70.5f, 62f),
                )) {
                    drawLine(gold.copy(alpha = 0.80f * alpha), a, b, strokeWidth = 1.5f, cap = StrokeCap.Round)
                }
                val barding = Path().apply { moveTo(35.5f, 56.5f); quadraticTo(52f, 63f, 66.5f, 56.5f) }
                drawPath(barding, gold, style = Stroke(2.1f, cap = StrokeCap.Round))
                drawCircle(jewel, radius = 2.35f, center = Offset(51f, 59.8f))

                // Fierce Imperial eye, brow ridge, flared nostril & sculpted mouth cleft
                drawLine(c.stroke.copy(alpha = 0.90f * alpha), Offset(34.5f, 27.8f), Offset(41.5f, 29.8f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                drawCircle(c.stroke.copy(alpha = alpha), radius = 2.3f, center = Offset(38f, 30.8f))
                drawCircle(sheen, radius = 0.9f, center = Offset(37.3f, 30.1f))
                drawCircle(c.stroke.copy(alpha = 0.85f * alpha), radius = 1.5f, center = Offset(25.5f, 41.5f))
                drawLine(c.stroke.copy(alpha = 0.85f * alpha), Offset(24.5f, 46.5f), Offset(32.5f, 44.5f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawImperialPedestal(halfW = 28f)
            }

            PieceType.BISHOP -> {
                // Open-mitered Imperial Collector Bishop with trefoil gilded finial & jeweled collar
                val mitre = Path().apply {
                    moveTo(50f, 16.5f)
                    cubicTo(64f, 24.5f, 68f, 39.5f, 60f, 50f)
                    cubicTo(64f, 57.5f, 67.5f, 64.5f, 70f, 71.2f)
                    lineTo(30f, 71.2f)
                    cubicTo(32.5f, 64.5f, 36f, 57.5f, 40f, 50f)
                    cubicTo(32f, 39.5f, 36f, 24.5f, 50f, 16.5f); close()
                }
                val shade = Path().apply {
                    moveTo(50f, 16.5f)
                    cubicTo(64f, 24.5f, 68f, 39.5f, 60f, 50f)
                    cubicTo(64f, 57.5f, 67.5f, 64.5f, 70f, 71.2f); lineTo(50f, 71.2f); close()
                }
                drawVolumetricBody(mitre, shade, c, alpha, sw, shadeAlpha = 0.56f)
                // Trefoil golden finial crest
                drawCircle(gold, radius = 3.2f, center = Offset(50f, 11.2f))
                drawCircle(gold, radius = 2.15f, center = Offset(46f, 13.8f))
                drawCircle(gold, radius = 2.15f, center = Offset(54f, 13.8f))
                // Open-mitered slash + gilded filigree cross & sapphire/ruby heart
                drawLine(c.stroke.copy(alpha = alpha), Offset(43f, 38f), Offset(60.5f, 26f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawLine(gold, Offset(50f, 24f), Offset(50f, 43.5f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                drawLine(gold, Offset(42.5f, 33f), Offset(57.5f, 33f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                drawCircle(jewel, radius = 2.5f, center = Offset(50f, 33f))
                // Broad gilded Imperial collar
                drawRoundRect(c.fill.copy(alpha = alpha), Offset(36f, 48.8f), Size(28f, 5.0f), CornerRadius(2.5f, 2.5f))
                drawRoundRect(c.stroke.copy(alpha = alpha), Offset(36f, 48.8f), Size(28f, 5.0f), CornerRadius(2.5f, 2.5f), style = Stroke(1.9f))
                drawLine(gold, Offset(38f, 51.3f), Offset(62f, 51.3f), strokeWidth = 1.8f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(40.5f, 27f), Offset(39f, 41f), strokeWidth = 2.1f, cap = StrokeCap.Round)
                drawImperialPedestal(halfW = 28f)
            }

            PieceType.QUEEN -> {
                val crown = Path().apply {
                    moveTo(18.5f, 26.5f); lineTo(31f, 47.5f); lineTo(35f, 19.5f); lineTo(43.5f, 44f)
                    lineTo(50f, 15f); lineTo(56.5f, 44f); lineTo(65f, 19.5f); lineTo(69f, 47.5f)
                    lineTo(81.5f, 26.5f); lineTo(70.5f, 71.2f); lineTo(29.5f, 71.2f); close()
                }
                val shade = Path().apply {
                    moveTo(50f, 15f); lineTo(56.5f, 44f); lineTo(65f, 19.5f); lineTo(69f, 47.5f)
                    lineTo(81.5f, 26.5f); lineTo(70.5f, 71.2f); lineTo(50f, 71.2f); close()
                }
                drawVolumetricBody(crown, shade, c, alpha, sw, shadeAlpha = 0.56f)
                for (pt in listOf(Offset(18.5f, 23.8f), Offset(35f, 16.8f), Offset(50f, 12.2f), Offset(65f, 16.8f), Offset(81.5f, 23.8f))) {
                    drawCircle(gold, radius = 3.2f, center = pt)
                    drawCircle(c.stroke.copy(alpha = alpha), radius = 3.2f, center = pt, style = Stroke(1.6f))
                }
                val arc1 = Path().apply { moveTo(31f, 54.5f); quadraticTo(50f, 49f, 69f, 54.5f) }
                val arc2 = Path().apply { moveTo(30f, 63.5f); quadraticTo(50f, 58.5f, 70f, 63.5f) }
                drawPath(arc1, gold, style = Stroke(2.2f, cap = StrokeCap.Round))
                drawPath(arc2, gold, style = Stroke(2.0f, cap = StrokeCap.Round))
                drawCircle(jewel, radius = 3.2f, center = Offset(50f, 57.5f))
                drawCircle(gold, radius = 3.2f, center = Offset(50f, 57.5f), style = Stroke(1.5f))
                drawImperialPedestal(halfW = 28.5f)
            }

            PieceType.KING -> {
                val cross = Path().apply {
                    moveTo(47f, 7.5f); lineTo(53f, 7.5f); lineTo(51.8f, 13.5f)
                    lineTo(58f, 12.2f); lineTo(58f, 17.5f); lineTo(51.8f, 16.5f)
                    lineTo(52.2f, 24.5f); lineTo(47.8f, 24.5f); lineTo(48.2f, 16.5f)
                    lineTo(42f, 17.5f); lineTo(42f, 12.2f); lineTo(48.2f, 13.5f); close()
                }
                drawPath(cross, gold, style = Fill)
                drawPath(cross, c.stroke.copy(alpha = alpha), style = Stroke(1.8f, join = StrokeJoin.Round))

                val body = Path().apply {
                    moveTo(50f, 32f)
                    cubicTo(45f, 20.5f, 24.5f, 21f, 24f, 37.5f)
                    cubicTo(23.5f, 48.5f, 30.5f, 55.5f, 31f, 71.2f)
                    lineTo(69f, 71.2f)
                    cubicTo(69.5f, 55.5f, 76.5f, 48.5f, 76f, 37.5f)
                    cubicTo(75.5f, 21f, 55f, 20.5f, 50f, 32f); close()
                }
                val shade = Path().apply {
                    moveTo(50f, 32f)
                    cubicTo(55f, 20.5f, 75.5f, 21f, 76f, 37.5f)
                    cubicTo(76.5f, 48.5f, 69.5f, 55.5f, 69f, 71.2f); lineTo(50f, 71.2f); close()
                }
                drawVolumetricBody(body, shade, c, alpha, sw, shadeAlpha = 0.56f)
                val leftRib = Path().apply { moveTo(38f, 28f); quadraticTo(34f, 42f, 39f, 54.5f) }
                val rightRib = Path().apply { moveTo(62f, 28f); quadraticTo(66f, 42f, 61f, 54.5f) }
                drawPath(leftRib, gold, style = Stroke(1.9f, cap = StrokeCap.Round))
                drawPath(rightRib, gold, style = Stroke(1.9f, cap = StrokeCap.Round))
                drawLine(gold, Offset(50f, 31f), Offset(50f, 55.5f), strokeWidth = 2.2f)
                val collar = Path().apply { moveTo(31.5f, 56.5f); quadraticTo(50f, 52f, 68.5f, 56.5f) }
                val lowerCollar = Path().apply { moveTo(31f, 63.5f); quadraticTo(50f, 59f, 69f, 63.5f) }
                drawPath(collar, gold, style = Stroke(2.2f, cap = StrokeCap.Round))
                drawPath(lowerCollar, gold, style = Stroke(1.9f, cap = StrokeCap.Round))
                drawCircle(jewel, radius = 3.2f, center = Offset(50f, 59f))
                drawCircle(gold, radius = 3.2f, center = Offset(50f, 59f), style = Stroke(1.5f))
                drawImperialPedestal(halfW = 29f)
            }
        }
    }
}
