package com.reti.app.theme.pieces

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
import com.reti.app.chess.PieceType

/**
 * Architectural & stylized studio piece families:
 * - [drawModernSculpture]: Dual-facet OLED obsidian & champagne-gold architectural monoliths.
 * - [drawWashiWoodblock]: Museum-grade Kyoto Zen lacquer (*urushi*) & *hinoki* woodblock
 *   chessmen with *kintsugi* antique gold leaf, upturned temple eaves, and restrained vermilion accents.
 */
internal object SculptedModernPieces {

    fun DrawScope.drawModernSculpture(type: PieceType, c: PieceColors, alpha: Float) {
        val sw = 2.4f
        val accent = c.detail.copy(alpha = alpha)

        fun drawArchitecturalPlinth(halfW: Float) {
            val base = Path().apply {
                moveTo(50f - halfW + 4f, 74f); lineTo(50f + halfW - 4f, 74f)
                lineTo(50f + halfW, 85.5f); lineTo(50f - halfW, 85.5f); close()
            }
            val rightFacet = Path().apply {
                moveTo(50f, 74f); lineTo(50f + halfW - 4f, 74f)
                lineTo(50f + halfW, 85.5f); lineTo(50f, 85.5f); close()
            }
            drawVolumetricBody(base, rightFacet, c, alpha, sw, shadeAlpha = 0.72f)
            drawLine(accent, Offset(50f - halfW + 5f, 79.6f), Offset(50f + halfW - 5f, 79.6f), strokeWidth = 1.8f, cap = StrokeCap.Butt)
        }

        when (type) {
            PieceType.PAWN -> {
                val body = Path().apply {
                    moveTo(43f, 44f); lineTo(57f, 44f)
                    cubicTo(58f, 55f, 64f, 65f, 68f, 74f)
                    lineTo(32f, 74f)
                    cubicTo(36f, 65f, 42f, 55f, 43f, 44f); close()
                }
                val right = Path().apply {
                    moveTo(50f, 44f); lineTo(57f, 44f)
                    cubicTo(58f, 55f, 64f, 65f, 68f, 74f); lineTo(50f, 74f); close()
                }
                drawVolumetricBody(body, right, c, alpha, sw, shadeAlpha = 0.72f)
                drawLine(accent, Offset(38f, 44.5f), Offset(62f, 44.5f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawCircle(c.fill.copy(alpha = alpha), radius = 11.8f, center = Offset(50f, 30.5f))
                drawArc(
                    color = c.shade.copy(alpha = 0.65f * alpha),
                    startAngle = -70f,
                    sweepAngle = 155f,
                    useCenter = false,
                    topLeft = Offset(39.2f, 19.7f),
                    size = Size(21.6f, 21.6f),
                    style = Stroke(4.2f, cap = StrokeCap.Round),
                )
                drawCircle(c.stroke.copy(alpha = alpha), radius = 11.8f, center = Offset(50f, 30.5f), style = Stroke(sw))
                drawLine(accent.copy(alpha = 0.65f * alpha), Offset(50f, 49f), Offset(50f, 70f), strokeWidth = 1.4f)
                drawArchitecturalPlinth(halfW = 24f)
            }

            PieceType.ROOK -> {
                val body = Path().apply {
                    moveTo(27f, 20f); lineTo(37f, 20f); lineTo(37f, 28f)
                    lineTo(45f, 28f); lineTo(45f, 20f); lineTo(55f, 20f)
                    lineTo(55f, 28f); lineTo(63f, 28f); lineTo(63f, 20f)
                    lineTo(73f, 20f); lineTo(73f, 34f); lineTo(63f, 40f)
                    lineTo(67f, 74f); lineTo(33f, 74f); lineTo(37f, 40f); lineTo(27f, 34f); close()
                }
                val right = Path().apply {
                    moveTo(50f, 20f); lineTo(55f, 20f); lineTo(55f, 28f); lineTo(63f, 28f); lineTo(63f, 20f)
                    lineTo(73f, 20f); lineTo(73f, 34f); lineTo(63f, 40f); lineTo(67f, 74f); lineTo(50f, 74f); close()
                }
                drawVolumetricBody(body, right, c, alpha, sw, shadeAlpha = 0.72f)
                drawLine(accent, Offset(32f, 35.5f), Offset(68f, 35.5f), strokeWidth = 2.0f)
                drawLine(accent, Offset(50f, 44f), Offset(50f, 68f), strokeWidth = 2.3f, cap = StrokeCap.Butt)
                drawArchitecturalPlinth(halfW = 27.5f)
            }

            PieceType.KNIGHT -> {
                val body = Path().apply {
                    moveTo(30f, 74f)
                    cubicTo(30f, 59f, 42f, 53f, 44f, 44f)
                    lineTo(31f, 49f); lineTo(22f, 44f); lineTo(25f, 33f)
                    cubicTo(32f, 26f, 40f, 21f, 46f, 13f)
                    lineTo(54f, 20f)
                    cubicTo(68f, 24f, 76f, 42f, 71f, 74f); close()
                }
                val rightFacet = Path().apply {
                    moveTo(49f, 17f); lineTo(54f, 20f)
                    cubicTo(68f, 24f, 76f, 42f, 71f, 74f); lineTo(52f, 74f)
                    cubicTo(57f, 52f, 55f, 34f, 49f, 17f); close()
                }
                drawVolumetricBody(body, rightFacet, c, alpha, sw, shadeAlpha = 0.72f)
                val crest = Path().apply { moveTo(52f, 22f); cubicTo(64f, 32f, 66f, 51f, 61f, 70f) }
                drawPath(crest, accent, style = Stroke(2.2f, cap = StrokeCap.Round))
                drawLine(accent.copy(alpha = 0.7f * alpha), Offset(28f, 39f), Offset(43f, 34f), strokeWidth = 1.6f)
                drawCircle(accent, radius = 2.5f, center = Offset(39f, 30.5f))
                drawArchitecturalPlinth(halfW = 27.5f)
            }

            PieceType.BISHOP -> {
                val body = Path().apply {
                    moveTo(50f, 18f)
                    cubicTo(64f, 28f, 67f, 42f, 59f, 52f)
                    lineTo(67f, 74f); lineTo(33f, 74f); lineTo(41f, 52f)
                    cubicTo(33f, 42f, 36f, 28f, 50f, 18f); close()
                }
                val right = Path().apply {
                    moveTo(50f, 18f)
                    cubicTo(64f, 28f, 67f, 42f, 59f, 52f)
                    lineTo(67f, 74f); lineTo(50f, 74f); close()
                }
                drawVolumetricBody(body, right, c, alpha, sw, shadeAlpha = 0.72f)
                drawCircle(accent, radius = 4.2f, center = Offset(50f, 12.5f))
                drawLine(accent, Offset(42f, 40f), Offset(60f, 27f), strokeWidth = 2.8f, cap = StrokeCap.Round)
                drawLine(accent, Offset(38f, 52.5f), Offset(62f, 52.5f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                drawLine(accent.copy(alpha = 0.65f * alpha), Offset(50f, 55f), Offset(50f, 70f), strokeWidth = 1.5f)
                drawArchitecturalPlinth(halfW = 27.5f)
            }

            PieceType.QUEEN -> {
                val body = Path().apply {
                    moveTo(20f, 27f); lineTo(33f, 47f); lineTo(37f, 21f); lineTo(44f, 44f)
                    lineTo(50f, 16f); lineTo(56f, 44f); lineTo(63f, 21f); lineTo(67f, 47f)
                    lineTo(80f, 27f); lineTo(69f, 74f); lineTo(31f, 74f); close()
                }
                val right = Path().apply {
                    moveTo(50f, 16f); lineTo(56f, 44f); lineTo(63f, 21f); lineTo(67f, 47f)
                    lineTo(80f, 27f); lineTo(69f, 74f); lineTo(50f, 74f); close()
                }
                drawVolumetricBody(body, right, c, alpha, sw, shadeAlpha = 0.72f)
                for (pt in listOf(Offset(20f, 24.5f), Offset(37f, 18.5f), Offset(50f, 13.5f), Offset(63f, 18.5f), Offset(80f, 24.5f))) {
                    drawCircle(accent, radius = 3.0f, center = pt)
                }
                drawLine(accent, Offset(34f, 56f), Offset(66f, 56f), strokeWidth = 2.1f)
                drawCircle(accent, radius = 2.6f, center = Offset(50f, 64f))
                drawArchitecturalPlinth(halfW = 28.5f)
            }

            PieceType.KING -> {
                drawLine(accent, Offset(50f, 8.5f), Offset(50f, 25f), strokeWidth = 3.2f, cap = StrokeCap.Butt)
                drawLine(accent, Offset(42f, 15.5f), Offset(58f, 15.5f), strokeWidth = 3.0f, cap = StrokeCap.Butt)
                drawCircle(c.fill.copy(alpha = alpha), radius = 2.2f, center = Offset(50f, 15.5f))

                val body = Path().apply {
                    moveTo(28f, 30f); quadraticTo(50f, 21f, 72f, 30f)
                    cubicTo(72f, 42f, 66f, 48f, 64f, 53f)
                    lineTo(69f, 74f); lineTo(31f, 74f); lineTo(36f, 53f)
                    cubicTo(34f, 48f, 28f, 42f, 28f, 30f); close()
                }
                val right = Path().apply {
                    moveTo(50f, 25.5f); quadraticTo(62f, 26f, 72f, 30f)
                    cubicTo(72f, 42f, 66f, 48f, 64f, 53f)
                    lineTo(69f, 74f); lineTo(50f, 74f); close()
                }
                drawVolumetricBody(body, right, c, alpha, sw, shadeAlpha = 0.72f)
                drawLine(accent, Offset(35f, 52.5f), Offset(65f, 52.5f), strokeWidth = 2.3f)
                drawLine(accent, Offset(50f, 29f), Offset(50f, 70f), strokeWidth = 1.9f)
                drawArchitecturalPlinth(halfW = 29f)
            }
        }
    }

    fun DrawScope.drawWashiWoodblock(type: PieceType, c: PieceColors, alpha: Float) {
        // Kyoto Zen craft palette: warm hinoki/porcelain ivory vs. kuro-urushi mirror black lacquer,
        // accented with antique kintsugi gold leaf & restrained shu-iro vermilion seal tones
        val sw = 2.05f
        val strokeCol = c.stroke.copy(alpha = alpha)
        val kintsugi = (if (c.isWhite) Color(0xFFA87E39) else Color(0xFFD9B87A)).copy(alpha = 0.92f * alpha)
        val vermilion = Color(0xFFB3302A).copy(alpha = (if (c.isWhite) 0.90f else 0.94f) * alpha)
        val sheen = (if (c.isWhite) Color.White else Color(0xFFF3E6CF)).copy(alpha = (if (c.isWhite) 0.72f else 0.24f) * alpha)
        val recessShadow = (if (c.isWhite) Color(0xFFCBBBA0) else Color(0xFF0A0908)).copy(alpha = (if (c.isWhite) 0.55f else 0.80f) * alpha)

        // Silky Japanese ceramic / kuro-urushi lacquer directional brush
        fun zenBrush(leftX: Float, rightX: Float): Brush {
            val stops = if (c.isWhite) {
                arrayOf(
                    0.00f to Color(0xFFF1E8D9).copy(alpha = alpha),
                    0.26f to Color(0xFFFFFEF9).copy(alpha = alpha),
                    0.56f to Color(0xFFF9F3E7).copy(alpha = alpha),
                    0.85f to Color(0xFFE5DAC6).copy(alpha = alpha),
                    1.00f to Color(0xFFECE2D0).copy(alpha = alpha),
                )
            } else {
                arrayOf(
                    0.00f to Color(0xFF2D2925).copy(alpha = alpha),
                    0.26f to Color(0xFF423C36).copy(alpha = alpha),
                    0.56f to Color(0xFF231F1C).copy(alpha = alpha),
                    0.86f to Color(0xFF13110F).copy(alpha = alpha),
                    1.00f to Color(0xFF272320).copy(alpha = alpha),
                )
            }
            return Brush.horizontalGradient(colorStops = stops, startX = leftX, endX = rightX)
        }

        fun fillZen(path: Path, leftX: Float, rightX: Float, outline: Float = sw) {
            drawPath(path, brush = zenBrush(leftX, rightX), style = Fill)
            drawPath(path, strokeCol, style = Stroke(width = outline, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Turned Zen lacquer orb (Pawn hoju sphere, Bishop jewel, Queen kanzashi pearls)
        fun drawZenOrb(center: Offset, radius: Float, tintVermilion: Boolean = false, outline: Float = 1.85f) {
            val hi = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f)
            val cols = when {
                tintVermilion -> listOf(
                    Color(0xFFDF5A50).copy(alpha = alpha),
                    Color(0xFFB3302A).copy(alpha = alpha),
                    Color(0xFF7D1C18).copy(alpha = alpha),
                )
                c.isWhite -> listOf(
                    Color(0xFFFFFFFF).copy(alpha = alpha),
                    Color(0xFFF9F3E6).copy(alpha = alpha),
                    Color(0xFFDCCEB6).copy(alpha = alpha),
                )
                else -> listOf(
                    Color(0xFF4D463F).copy(alpha = alpha),
                    Color(0xFF231F1C).copy(alpha = alpha),
                    Color(0xFF100E0C).copy(alpha = alpha),
                )
            }
            drawCircle(Brush.radialGradient(cols, center = hi, radius = radius * 1.45f), radius, center)
            drawCircle(Color.White.copy(alpha = (if (tintVermilion || c.isWhite) 0.70f else 0.34f) * alpha), (radius * 0.23f).coerceAtLeast(0.8f), hi)
            drawCircle(strokeCol, radius, center, style = Stroke(outline))
        }

        // Graceful Kyoto temple plinth with slightly upturned eave bevel & kintsugi gold inlay
        fun drawZenPlinth(halfW: Float, withVermilionLine: Boolean = false) {
            val upper = Path().apply {
                val uw = halfW - 4.2f
                moveTo(50f - uw + 1.5f, 70.6f); lineTo(50f + uw - 1.5f, 70.6f)
                quadraticTo(50f + uw + 1.0f, 73.2f, 50f + uw, 75.4f)
                lineTo(50f - uw, 75.4f)
                quadraticTo(50f - uw - 1.0f, 73.2f, 50f - uw + 1.5f, 70.6f)
                close()
            }
            fillZen(upper, 50f - halfW, 50f + halfW, outline = 1.8f)

            val plinth = Path().apply {
                moveTo(50f - halfW + 1.6f, 75.2f)
                quadraticTo(50f, 74.2f, 50f + halfW - 1.6f, 75.2f)
                cubicTo(50f + halfW + 1.2f, 78.2f, 50f + halfW + 0.6f, 83.2f, 50f + halfW - 1.4f, 85.6f)
                lineTo(50f - halfW + 1.4f, 85.6f)
                cubicTo(50f - halfW - 0.6f, 83.2f, 50f - halfW - 1.2f, 78.2f, 50f - halfW + 1.6f, 75.2f)
                close()
            }
            fillZen(plinth, 50f - halfW, 50f + halfW, outline = 2.05f)

            // Delicate kintsugi gold & optional vermilion lacquer inlay band across the base
            val bandCol = if (withVermilionLine) vermilion else kintsugi
            drawLine(
                color = bandCol,
                start = Offset(50f - halfW + 5.2f, 80.8f),
                end = Offset(50f + halfW - 5.2f, 80.8f),
                strokeWidth = if (withVermilionLine) 2.05f else 1.65f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = sheen,
                start = Offset(50f - halfW + 5.0f, 77.2f),
                end = Offset(50f + halfW * 0.25f, 77.2f),
                strokeWidth = 1.25f,
                cap = StrokeCap.Round,
            )
        }

        when (type) {
            PieceType.PAWN -> {
                // Serene Kyoto Jizo / Bamboo-stemmed Zen Pawn with upturned kasa-eave collar & hoju jewel head
                val body = Path().apply {
                    moveTo(43.2f, 44.5f); lineTo(56.8f, 44.5f)
                    cubicTo(57.8f, 54.5f, 62.6f, 63.5f, 66.8f, 71.2f)
                    lineTo(33.2f, 71.2f)
                    cubicTo(37.4f, 63.5f, 42.2f, 54.5f, 43.2f, 44.5f)
                    close()
                }
                fillZen(body, 33f, 67f)
                // Quiet kimono-knot vertical gold seam + silk highlight
                drawLine(kintsugi.copy(alpha = 0.72f * alpha), Offset(50f, 49.5f), Offset(50f, 67.8f), strokeWidth = 1.45f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(44.2f, 49.2f), Offset(38.6f, 67.6f), strokeWidth = 1.85f, cap = StrokeCap.Round)

                // Gracefully upturned Japanese kasa-style collar rim
                val kasaCollar = Path().apply {
                    moveTo(33.2f, 41.2f)
                    quadraticTo(50f, 44.2f, 66.8f, 41.2f)
                    quadraticTo(63.5f, 46.2f, 58.2f, 46.4f)
                    lineTo(41.8f, 46.4f)
                    quadraticTo(36.5f, 46.2f, 33.2f, 41.2f)
                    close()
                }
                fillZen(kasaCollar, 33f, 67f, outline = 1.85f)
                drawLine(kintsugi, Offset(38.5f, 44.2f), Offset(61.5f, 44.2f), strokeWidth = 1.5f, cap = StrokeCap.Round)

                // Luminous turned Zen hoju jewel head + subtle top lotus bud nub
                drawZenOrb(center = Offset(50f, 29.4f), radius = 11.4f, outline = sw)
                drawCircle(kintsugi, radius = 2.0f, center = Offset(50f, 16.4f))
                drawZenPlinth(halfW = 24f)
            }

            PieceType.ROOK -> {
                // Kyoto Castle Tenshu Pagoda Tower: battered curved stone walls & sweeping upturned irimoya eaves!
                val wall = Path().apply {
                    moveTo(36.4f, 38.2f); lineTo(63.6f, 38.2f)
                    // Signature Japanese ishigaki concave-battered castle foundation walls
                    cubicTo(63.8f, 51.0f, 66.8f, 61.5f, 70.6f, 71.2f)
                    lineTo(29.4f, 71.2f)
                    cubicTo(33.2f, 61.5f, 36.2f, 51.0f, 36.4f, 38.2f)
                    close()
                }
                fillZen(wall, 29f, 71f)

                // Subtle shoji/timber vertical pillar accents & recessed lintel shadow
                drawLine(recessShadow, Offset(36.5f, 41.2f), Offset(63.5f, 41.2f), strokeWidth = 2.1f)
                drawLine(kintsugi.copy(alpha = 0.80f * alpha), Offset(43.2f, 45.2f), Offset(41.4f, 67.5f), strokeWidth = 1.45f, cap = StrokeCap.Round)
                drawLine(kintsugi.copy(alpha = 0.80f * alpha), Offset(56.8f, 45.2f), Offset(58.6f, 67.5f), strokeWidth = 1.45f, cap = StrokeCap.Round)
                // Centered vermilion castle-gate window arch
                val arch = Path().apply {
                    moveTo(46.2f, 61.8f); lineTo(46.2f, 53.6f)
                    quadraticTo(50f, 49.6f, 53.8f, 53.6f); lineTo(53.8f, 61.8f); close()
                }
                drawPath(arch, color = vermilion.copy(alpha = 0.78f * alpha), style = Fill)
                drawPath(arch, strokeCol, style = Stroke(1.35f, join = StrokeJoin.Round))

                // Sweeping upturned Japanese pagoda roof eave + 3 crisp temple battlements
                val pagodaCrown = Path().apply {
                    moveTo(21.2f, 30.8f)
                    // Upturned left sori roof tip sweeping cleanly up to the battlements!
                    quadraticTo(26.5f, 29.2f, 29.5f, 20.4f)
                    lineTo(38.2f, 20.4f); lineTo(38.2f, 26.8f)
                    lineTo(45.4f, 26.8f); lineTo(45.4f, 19.2f)
                    lineTo(54.6f, 19.2f); lineTo(54.6f, 26.8f)
                    lineTo(61.8f, 26.8f); lineTo(61.8f, 20.4f)
                    lineTo(70.5f, 20.4f)
                    // Matching upturned right sori roof tip!
                    quadraticTo(73.5f, 29.2f, 78.8f, 30.8f)
                    quadraticTo(71.5f, 38.2f, 63.8f, 39.2f)
                    lineTo(36.2f, 39.2f)
                    quadraticTo(28.5f, 38.2f, 21.2f, 30.8f)
                    close()
                }
                fillZen(pagodaCrown, 21f, 79f)
                // Gold eave trim tracing the graceful upward roof sweep
                val eaveTrim = Path().apply {
                    moveTo(26.4f, 32.8f); quadraticTo(50f, 36.2f, 73.6f, 32.8f)
                }
                drawPath(eaveTrim, kintsugi, style = Stroke(1.85f, cap = StrokeCap.Round))
                drawZenPlinth(halfW = 27.5f)
            }

            PieceType.KNIGHT -> {
                // Sculpted Kyoto Woodblock & Lacquer Stallion (matching Washi's acclaimed home icon!)
                val rearEar = Path().apply {
                    moveTo(50.2f, 19.5f); lineTo(56.6f, 13.0f); lineTo(59.2f, 21.5f); close()
                }
                drawPath(rearEar, color = (if (c.isWhite) Color(0xFFE2D6C2) else Color(0xFF181614)).copy(alpha = alpha), style = Fill)
                drawPath(rearEar, strokeCol, style = Stroke(1.85f, join = StrokeJoin.Round))

                val horse = Path().apply {
                    moveTo(30.4f, 71.2f)
                    cubicTo(30.6f, 58.2f, 41.2f, 52.0f, 44.4f, 43.4f)
                    quadraticTo(38.4f, 46.8f, 32.4f, 48.0f)
                    cubicTo(25.8f, 48.8f, 21.4f, 45.0f, 22.4f, 39.2f)
                    cubicTo(23.5f, 33.2f, 30.6f, 27.2f, 39.0f, 22.0f)
                    lineTo(43.8f, 12.6f)
                    lineTo(50.4f, 18.8f)
                    // Sweeping calligraphic arched neck silhouette
                    cubicTo(64.5f, 22.5f, 75.4f, 36.5f, 74.2f, 53.5f)
                    cubicTo(73.6f, 60.5f, 72.4f, 66.2f, 70.8f, 71.2f)
                    close()
                }
                fillZen(horse, 22f, 75f)

                // Flowing multi-strand sumi/maki-e calligraphy mane waves
                val maneMain = Path().apply {
                    moveTo(55.4f, 22.8f); cubicTo(66.2f, 32.5f, 68.5f, 50.2f, 63.2f, 68.0f)
                }
                drawPath(maneMain, kintsugi, style = Stroke(2.25f, cap = StrokeCap.Round))
                val waves = listOf(
                    Triple(Offset(59.4f, 28.5f), Offset(65.5f, 30.0f), Offset(69.8f, 33.4f)),
                    Triple(Offset(62.2f, 37.8f), Offset(68.2f, 39.2f), Offset(72.0f, 42.6f)),
                    Triple(Offset(63.4f, 47.4f), Offset(69.2f, 48.8f), Offset(72.2f, 52.2f)),
                    Triple(Offset(62.4f, 56.8f), Offset(67.6f, 58.2f), Offset(70.4f, 61.4f)),
                )
                for ((a, ctrl, b) in waves) {
                    val w = Path().apply { moveTo(a.x, a.y); quadraticTo(ctrl.x, ctrl.y, b.x, b.y) }
                    drawPath(w, kintsugi.copy(alpha = 0.80f * alpha), style = Stroke(1.55f, cap = StrokeCap.Round))
                }

                // Restrained Kyoto crimson ornamental chest cord & tassel bead!
                val cord = Path().apply { moveTo(36.2f, 56.2f); quadraticTo(47.0f, 60.4f, 58.5f, 55.2f) }
                drawPath(cord, vermilion, style = Stroke(1.85f, cap = StrokeCap.Round))
                drawCircle(kintsugi, radius = 2.0f, center = Offset(46.8f, 58.4f))

                // Serene ink eye, curved muzzle line & ceramic/lacquer specular gleam
                drawOval(strokeCol, Offset(36.4f, 28.8f), Size(4.4f, 3.0f))
                drawCircle(sheen, radius = 0.85f, center = Offset(37.8f, 29.8f))
                drawLine(kintsugi.copy(alpha = 0.82f * alpha), Offset(25.2f, 43.2f), Offset(33.2f, 41.6f), strokeWidth = 1.55f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(30.4f, 30.8f), Offset(41.2f, 22.0f), strokeWidth = 1.9f, cap = StrokeCap.Round)

                drawZenPlinth(halfW = 27.5f)
            }

            PieceType.BISHOP -> {
                // Zen Monk Sacred Lotus-Bud (Hoju) Mitre with kintsugi gold cleft & quiet dharma circle
                val robe = Path().apply {
                    moveTo(41.2f, 51.2f); lineTo(58.8f, 51.2f)
                    cubicTo(61.4f, 58.8f, 66.0f, 65.2f, 69.6f, 71.2f)
                    lineTo(30.4f, 71.2f)
                    cubicTo(34.0f, 65.2f, 38.6f, 58.8f, 41.2f, 51.2f)
                    close()
                }
                fillZen(robe, 30f, 70f)
                // Diagonal monk kesa robe lapel line
                drawLine(kintsugi.copy(alpha = 0.78f * alpha), Offset(43.4f, 54.0f), Offset(60.5f, 68.4f), strokeWidth = 1.6f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(42.5f, 55.2f), Offset(36.4f, 67.8f), strokeWidth = 1.9f, cap = StrokeCap.Round)

                // Pointed lotus-bud mitre silhouette with real carved diagonal slit
                val mitre = Path().apply {
                    moveTo(50f, 15.6f)
                    cubicTo(59.2f, 21.8f, 64.4f, 27.5f, 64.6f, 31.8f)
                    lineTo(50.2f, 40.6f)
                    lineTo(53.0f, 42.6f)
                    lineTo(64.8f, 35.4f)
                    cubicTo(64.8f, 42.4f, 61.8f, 47.8f, 57.6f, 51.2f)
                    lineTo(42.4f, 51.2f)
                    cubicTo(33.4f, 44.2f, 34.4f, 26.2f, 50f, 15.6f)
                    close()
                }
                fillZen(mitre, 34f, 66f)
                // Gold kintsugi vein tracing the sacred mitre cut + delicate lotus-petal highlight
                drawLine(kintsugi, Offset(50.4f, 40.8f), Offset(64.2f, 32.8f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                val domeHi = Path().apply { moveTo(45.6f, 21.6f); cubicTo(39.6f, 29.0f, 39.2f, 39.0f, 43.2f, 46.8f) }
                drawPath(domeHi, sheen, style = Stroke(2.1f, cap = StrokeCap.Round))

                // Vermilion lacquer monk sash collar + sacred lotus finial jewel
                val collar = Path().apply {
                    moveTo(35.6f, 49.4f); quadraticTo(50f, 52.4f, 64.4f, 49.4f)
                    quadraticTo(62.2f, 54.0f, 58.6f, 54.2f); lineTo(41.4f, 54.2f)
                    quadraticTo(37.8f, 54.0f, 35.6f, 49.4f); close()
                }
                fillZen(collar, 35f, 65f, outline = 1.8f)
                drawLine(vermilion, Offset(40.2f, 52.0f), Offset(59.8f, 52.0f), strokeWidth = 1.9f, cap = StrokeCap.Round)
                drawZenOrb(center = Offset(50f, 12.6f), radius = 3.6f, outline = 1.75f)
                drawZenPlinth(halfW = 27.5f)
            }

            PieceType.QUEEN -> {
                // Imperial Kyoto Kiku (Chrysanthemum) & Folding-Fan Coronet with vermilion kanzashi center jewel!
                val kimono = Path().apply {
                    moveTo(35.4f, 51.4f); lineTo(64.6f, 51.4f)
                    cubicTo(65.0f, 59.0f, 67.6f, 65.2f, 70.6f, 71.2f)
                    lineTo(29.4f, 71.2f)
                    cubicTo(32.4f, 65.2f, 35.0f, 59.0f, 35.4f, 51.4f)
                    close()
                }
                fillZen(kimono, 29f, 71f)

                // Sweeping 5-petal imperial folding-fan crown
                val crown = Path().apply {
                    moveTo(19.6f, 28.4f)
                    quadraticTo(28.0f, 39.2f, 33.4f, 42.4f)
                    quadraticTo(34.6f, 31.8f, 36.4f, 21.8f)
                    quadraticTo(41.8f, 35.2f, 44.6f, 39.6f)
                    quadraticTo(47.4f, 27.8f, 50.0f, 17.4f)
                    quadraticTo(52.6f, 27.8f, 55.4f, 39.6f)
                    quadraticTo(58.2f, 35.2f, 63.6f, 21.8f)
                    quadraticTo(65.4f, 31.8f, 66.6f, 42.4f)
                    quadraticTo(72.0f, 39.2f, 80.4f, 28.4f)
                    cubicTo(75.5f, 39.8f, 70.2f, 46.8f, 65.2f, 51.8f)
                    lineTo(34.8f, 51.8f)
                    cubicTo(29.8f, 46.8f, 24.5f, 39.8f, 19.6f, 28.4f)
                    close()
                }
                fillZen(crown, 19f, 81f)

                // Graceful gold fan ribs radiating upward & kimono obi sash
                drawLine(kintsugi.copy(alpha = 0.72f * alpha), Offset(50f, 46.5f), Offset(50f, 25.0f), strokeWidth = 1.5f, cap = StrokeCap.Round)
                drawLine(kintsugi.copy(alpha = 0.65f * alpha), Offset(43.5f, 47.0f), Offset(37.8f, 29.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)
                drawLine(kintsugi.copy(alpha = 0.65f * alpha), Offset(56.5f, 47.0f), Offset(62.2f, 29.5f), strokeWidth = 1.35f, cap = StrokeCap.Round)

                // Kanzashi hairpin jewels crowning the tips (signature Kyoto vermilion centerpiece!)
                drawZenOrb(Offset(19.6f, 26.2f), 2.9f, outline = 1.65f)
                drawZenOrb(Offset(36.4f, 19.6f), 3.1f, outline = 1.65f)
                drawZenOrb(Offset(50.0f, 14.4f), 3.9f, tintVermilion = true, outline = 1.75f)
                drawZenOrb(Offset(63.6f, 19.6f), 3.1f, outline = 1.65f)
                drawZenOrb(Offset(80.4f, 26.2f), 2.9f, outline = 1.65f)

                // Woven kimono obi waist band with gold & vermilion lacquer cord
                drawRoundRect(zenBrush(32f, 68f), Offset(33.2f, 50.0f), Size(33.6f, 7.2f), CornerRadius(3.4f, 3.4f))
                drawRoundRect(strokeCol, Offset(33.2f, 50.0f), Size(33.6f, 7.2f), CornerRadius(3.4f, 3.4f), style = Stroke(1.85f))
                drawLine(kintsugi, Offset(36.5f, 53.6f), Offset(63.5f, 53.6f), strokeWidth = 1.9f, cap = StrokeCap.Round)
                drawCircle(vermilion, radius = 2.1f, center = Offset(50f, 53.6f))
                drawLine(sheen, Offset(39.0f, 59.5f), Offset(35.8f, 68.0f), strokeWidth = 1.9f, cap = StrokeCap.Round)

                drawZenPlinth(halfW = 28.5f)
            }

            PieceType.KING -> {
                // Kyoto Sovereign King: Torii-inspired flared cross, gold crescent maedate brow & kimono obi!
                val robe = Path().apply {
                    moveTo(34.5f, 51.6f); lineTo(65.5f, 51.6f)
                    cubicTo(66.2f, 59.2f, 68.6f, 65.2f, 71.4f, 71.2f)
                    lineTo(28.6f, 71.2f)
                    cubicTo(31.4f, 65.2f, 33.8f, 59.2f, 34.5f, 51.6f)
                    close()
                }
                fillZen(robe, 28f, 72f)
                drawLine(sheen, Offset(38.4f, 58.6f), Offset(35.0f, 68.2f), strokeWidth = 2.1f, cap = StrokeCap.Round)

                // Torii-inspired sovereign cross finial (graceful upturned upper kasagi lintel!)
                val toriiCross = Path().apply {
                    moveTo(41.2f, 11.4f)
                    quadraticTo(50f, 14.0f, 58.8f, 11.4f)
                    lineTo(57.8f, 15.8f)
                    quadraticTo(54.2f, 16.8f, 52.0f, 16.8f)
                    lineTo(52.0f, 24.4f)
                    lineTo(48.0f, 24.4f)
                    lineTo(48.0f, 16.8f)
                    quadraticTo(45.8f, 16.8f, 42.2f, 15.8f)
                    close()
                }
                fillZen(toriiCross, 41f, 59f, outline = 1.75f)
                drawLine(kintsugi, Offset(48.0f, 8.2f), Offset(52.0f, 8.2f), strokeWidth = 2.4f, cap = StrokeCap.Round)
                drawLine(strokeCol, Offset(50f, 8.2f), Offset(50f, 13.0f), strokeWidth = 2.4f, cap = StrokeCap.Round)

                // Sculpted sovereign bell crown with serene Zen symmetry
                val crown = Path().apply {
                    moveTo(50f, 24.2f)
                    cubicTo(65.5f, 24.2f, 75.5f, 33.2f, 73.6f, 43.2f)
                    cubicTo(72.6f, 47.6f, 69.2f, 50.6f, 65.5f, 52.2f)
                    lineTo(34.5f, 52.2f)
                    cubicTo(30.8f, 50.6f, 27.4f, 47.6f, 26.4f, 43.2f)
                    cubicTo(24.5f, 33.2f, 34.5f, 24.2f, 50f, 24.2f)
                    close()
                }
                fillZen(crown, 26f, 74f)

                // Signature antique-gold rising crescent (kabuto maedate) & central vermilion sun dot!
                val crescent = Path().apply {
                    moveTo(33.2f, 34.4f)
                    quadraticTo(50f, 45.8f, 66.8f, 34.4f)
                }
                drawPath(crescent, kintsugi, style = Stroke(2.45f, cap = StrokeCap.Round))
                drawCircle(vermilion, radius = 3.0f, center = Offset(50f, 33.6f))
                drawCircle(kintsugi, radius = 3.0f, center = Offset(50f, 33.6f), style = Stroke(1.1f))
                val crownHi = Path().apply {
                    moveTo(33.6f, 29.2f); cubicTo(29.8f, 34.0f, 29.8f, 41.2f, 33.6f, 46.6f)
                }
                drawPath(crownHi, sheen, style = Stroke(2.1f, cap = StrokeCap.Round))

                // Layered ceremonial obi sash + Zen plinth with vermilion sovereign stripe
                drawRoundRect(zenBrush(32f, 68f), Offset(32.5f, 50.4f), Size(35.0f, 7.6f), CornerRadius(3.6f, 3.6f))
                drawRoundRect(strokeCol, Offset(32.5f, 50.4f), Size(35.0f, 7.6f), CornerRadius(3.6f, 3.6f), style = Stroke(1.9f))
                drawLine(kintsugi, Offset(35.8f, 54.2f), Offset(64.2f, 54.2f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                drawZenPlinth(halfW = 29f, withVermilionLine = true)
            }
        }
    }
}
