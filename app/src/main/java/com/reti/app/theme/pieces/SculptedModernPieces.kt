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
 * - [drawModernSculpture]: Gallery-grade satin alabaster & anodized obsidian titanium monoliths
 *   with brushed champagne-gold inlays, radial finials, and faceted museum lighting.
 * - [drawWashiWoodblock]: Museum-grade Kyoto Zen lacquer (*urushi*) & *hinoki* woodblock
 *   chessmen with *kintsugi* antique gold leaf, upturned temple eaves, and restrained vermilion accents.
 */
internal object SculptedModernPieces {

    fun DrawScope.drawModernSculpture(type: PieceType, c: PieceColors, alpha: Float) {
        val sw = 2.0f
        val strokeCol = c.stroke.copy(alpha = alpha)
        val gold = (if (c.isWhite) Color(0xFFB8924E) else Color(0xFFD9B778)).copy(alpha = alpha)
        val goldBright = (if (c.isWhite) Color(0xFFD8B779) else Color(0xFFF3DDA8)).copy(alpha = alpha)
        val rimSheen = (if (c.isWhite) Color.White else Color(0xFF9EA0B4)).copy(alpha = (if (c.isWhite) 0.78f else 0.34f) * alpha)
        val recess = (if (c.isWhite) Color(0xFFB8B2A6) else Color(0xFF060609)).copy(alpha = (if (c.isWhite) 0.62f else 0.88f) * alpha)

        // 5-stop museum gallery directional shader: satin alabaster vs. anodized obsidian titanium
        fun sculptureBrush(leftX: Float, rightX: Float): Brush {
            val stops = if (c.isWhite) {
                arrayOf(
                    0.00f to Color(0xFFE0DDD5).copy(alpha = alpha),
                    0.24f to Color(0xFFFFFFFF).copy(alpha = alpha),
                    0.50f to Color(0xFFF3F0E9).copy(alpha = alpha),
                    0.82f to Color(0xFFC9C4B9).copy(alpha = alpha),
                    1.00f to Color(0xFFDCD8CE).copy(alpha = alpha),
                )
            } else {
                arrayOf(
                    0.00f to Color(0xFF23232D).copy(alpha = alpha),
                    0.24f to Color(0xFF3E3E4E).copy(alpha = alpha),
                    0.50f to Color(0xFF1A1A23).copy(alpha = alpha),
                    0.82f to Color(0xFF0B0B10).copy(alpha = alpha),
                    1.00f to Color(0xFF282834).copy(alpha = alpha),
                )
            }
            return Brush.horizontalGradient(colorStops = stops, startX = leftX, endX = rightX)
        }

        fun goldBrush(leftX: Float, rightX: Float): Brush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.00f to Color(0xFF9A7539).copy(alpha = alpha),
                0.30f to goldBright,
                0.62f to gold,
                1.00f to Color(0xFF8B6830).copy(alpha = alpha),
            ),
            startX = leftX,
            endX = rightX,
        )

        fun fillSculpture(path: Path, leftX: Float, rightX: Float, outline: Float = sw) {
            drawPath(path, brush = sculptureBrush(leftX, rightX), style = Fill)
            drawPath(path, color = strokeCol, style = Stroke(width = outline, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Radial-shaded sculptural sphere (alabaster/obsidian or solid brushed champagne brass)
        fun drawGalleryOrb(center: Offset, radius: Float, solidGold: Boolean = false, outline: Float = 1.85f) {
            val hi = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
            val colors = when {
                solidGold -> listOf(
                    Color(0xFFFFF4D6).copy(alpha = alpha),
                    goldBright,
                    gold,
                    Color(0xFF7D5D29).copy(alpha = alpha),
                )
                c.isWhite -> listOf(
                    Color(0xFFFFFFFF).copy(alpha = alpha),
                    Color(0xFFF3F0E9).copy(alpha = alpha),
                    Color(0xFFCBC6BB).copy(alpha = alpha),
                    Color(0xFFA8A397).copy(alpha = alpha),
                )
                else -> listOf(
                    Color(0xFF535366).copy(alpha = alpha),
                    Color(0xFF23232F).copy(alpha = alpha),
                    Color(0xFF101016).copy(alpha = alpha),
                    Color(0xFF07070A).copy(alpha = alpha),
                )
            }
            drawCircle(Brush.radialGradient(colors, center = hi, radius = radius * 1.48f), radius, center)
            drawCircle(
                color = Color.White.copy(alpha = (if (solidGold || c.isWhite) 0.80f else 0.40f) * alpha),
                radius = (radius * 0.24f).coerceAtLeast(0.85f),
                center = hi,
            )
            drawCircle(strokeCol, radius, center, style = Stroke(outline))
        }

        // Precision two-tier architectural gallery plinth with recessed brushed-brass reveal
        fun drawGalleryPlinth(halfW: Float, sovereignDoubleGold: Boolean = false) {
            val collarW = halfW - 4.4f
            // Upper beveled gallery collar
            val upper = Path().apply {
                moveTo(50f - collarW + 2.4f, 70.6f); lineTo(50f + collarW - 2.4f, 70.6f)
                lineTo(50f + collarW, 75.2f); lineTo(50f - collarW, 75.2f); close()
            }
            fillSculpture(upper, 50f - collarW, 50f + collarW, outline = 1.8f)

            // Main chamfered architectural monolith base
            val plinth = Path().apply {
                moveTo(50f - halfW + 2.6f, 75.2f); lineTo(50f + halfW - 2.6f, 75.2f)
                lineTo(50f + halfW, 85.4f); lineTo(50f - halfW, 85.4f); close()
            }
            fillSculpture(plinth, 50f - halfW, 50f + halfW, outline = 2.05f)

            // Precision recessed brushed champagne-gold inlay bar
            drawLine(
                brush = goldBrush(50f - halfW + 4f, 50f + halfW - 4f),
                start = Offset(50f - halfW + 4.4f, 80.5f),
                end = Offset(50f + halfW - 4.4f, 80.5f),
                strokeWidth = if (sovereignDoubleGold) 2.25f else 1.85f,
                cap = StrokeCap.Butt,
            )
            if (sovereignDoubleGold) {
                drawLine(
                    brush = goldBrush(50f - collarW + 4f, 50f + collarW - 4f),
                    start = Offset(50f - collarW + 4.2f, 73.0f),
                    end = Offset(50f + collarW - 4.2f, 73.0f),
                    strokeWidth = 1.45f,
                    cap = StrokeCap.Butt,
                )
            }
            // Crisp specular top chamfer edge
            drawLine(
                color = rimSheen,
                start = Offset(50f - halfW + 4.2f, 76.8f),
                end = Offset(50f + halfW * 0.25f, 76.8f),
                strokeWidth = 1.25f,
                cap = StrokeCap.Round,
            )
        }

        // Precision floating brushed-brass ring collar
        fun drawBrassCollar(yTop: Float, halfW: Float, height: Float) {
            val left = 50f - halfW
            drawRoundRect(
                brush = goldBrush(left, 50f + halfW),
                topLeft = Offset(left, yTop),
                size = Size(halfW * 2f, height),
                cornerRadius = CornerRadius(height * 0.5f, height * 0.5f),
            )
            drawRoundRect(
                color = strokeCol,
                topLeft = Offset(left, yTop),
                size = Size(halfW * 2f, height),
                cornerRadius = CornerRadius(height * 0.5f, height * 0.5f),
                style = Stroke(1.55f),
            )
        }

        when (type) {
            PieceType.PAWN -> {
                // Brancusi-inspired parabolic column + floating brushed-brass collar + sculptural sphere
                val column = Path().apply {
                    moveTo(43.2f, 44.2f); lineTo(56.8f, 44.2f)
                    cubicTo(57.4f, 54.4f, 62.6f, 63.4f, 66.8f, 71.0f)
                    lineTo(33.2f, 71.0f)
                    cubicTo(37.4f, 63.4f, 42.6f, 54.4f, 43.2f, 44.2f)
                    close()
                }
                fillSculpture(column, 33f, 67f)
                drawLine(gold.copy(alpha = 0.72f * alpha), Offset(50f, 48.8f), Offset(50f, 68.4f), strokeWidth = 1.45f)
                drawLine(rimSheen, Offset(44.6f, 48.8f), Offset(38.8f, 68.0f), strokeWidth = 1.95f, cap = StrokeCap.Round)

                drawBrassCollar(yTop = 41.2f, halfW = 13.8f, height = 4.2f)
                drawGalleryOrb(center = Offset(50f, 29.0f), radius = 11.4f, outline = sw)
                drawGalleryPlinth(halfW = 24.5f)
            }

            PieceType.ROOK -> {
                // Monolithic brutalist gallery tower with recessed embrasures & cantilevered brass cornice
                val shaft = Path().apply {
                    moveTo(35.8f, 38.2f); lineTo(64.2f, 38.2f)
                    lineTo(68.2f, 71.0f); lineTo(31.8f, 71.0f)
                    close()
                }
                fillSculpture(shaft, 31f, 69f)
                // Twin vertical architectural champagne-gold flutes + studio rim highlight
                drawLine(gold.copy(alpha = 0.78f * alpha), Offset(50f, 42.8f), Offset(50f, 67.6f), strokeWidth = 2.0f)
                drawLine(rimSheen, Offset(40.8f, 43.0f), Offset(38.6f, 67.6f), strokeWidth = 2.2f, cap = StrokeCap.Round)

                // Recessed inner battlement shadow behind merlons
                drawRect(color = recess, topLeft = Offset(33.5f, 21.5f), size = Size(33f, 7.8f))

                // Precision architectural 3-merlon crown
                val crown = Path().apply {
                    moveTo(25.4f, 18.8f)
                    lineTo(35.8f, 18.8f); lineTo(35.8f, 26.8f)
                    lineTo(44.4f, 26.8f); lineTo(44.4f, 18.8f)
                    lineTo(55.6f, 18.8f); lineTo(55.6f, 26.8f)
                    lineTo(64.2f, 26.8f); lineTo(64.2f, 18.8f)
                    lineTo(74.6f, 18.8f)
                    lineTo(74.6f, 32.4f)
                    lineTo(65.2f, 37.8f)
                    lineTo(34.8f, 37.8f)
                    lineTo(25.4f, 32.4f)
                    close()
                }
                fillSculpture(crown, 25f, 75f)
                drawBrassCollar(yTop = 35.6f, halfW = 17.8f, height = 3.8f)
                drawLine(rimSheen, Offset(28.0f, 20.6f), Offset(33.8f, 20.6f), strokeWidth = 1.45f, cap = StrokeCap.Round)
                drawLine(rimSheen, Offset(46.2f, 20.6f), Offset(53.4f, 20.6f), strokeWidth = 1.45f, cap = StrokeCap.Round)
                drawGalleryPlinth(halfW = 27.5f)
            }

            PieceType.KNIGHT -> {
                // Flagship Gallery Equestrian Sculpture — aerodynamic S-curve neck, twin swept ears & twin brass mane ridges
                val rearEar = Path().apply {
                    moveTo(50.0f, 19.6f); lineTo(56.4f, 11.8f); lineTo(59.4f, 21.4f); close()
                }
                drawPath(rearEar, color = (if (c.isWhite) Color(0xFFCBC6BB) else Color(0xFF101016)).copy(alpha = alpha), style = Fill)
                drawPath(rearEar, strokeCol, style = Stroke(1.85f, join = StrokeJoin.Round))

                val stallion = Path().apply {
                    moveTo(29.8f, 71.0f)
                    // Sweeping proud gallery chest & throat curve
                    cubicTo(30.4f, 57.6f, 41.2f, 52.0f, 44.6f, 43.2f)
                    // Precision architectural jaw cut & sculpted muzzle
                    quadraticTo(38.4f, 46.8f, 31.8f, 48.0f)
                    cubicTo(25.4f, 48.8f, 21.0f, 45.2f, 22.0f, 39.0f)
                    cubicTo(23.0f, 33.0f, 30.2f, 26.8f, 38.8f, 21.4f)
                    // Sleek front swept ear
                    lineTo(43.8f, 11.4f)
                    lineTo(50.6f, 18.2f)
                    // Aerodynamic arched bronze-sculpture mane silhouette
                    cubicTo(65.6f, 21.6f, 76.2f, 36.2f, 74.6f, 54.6f)
                    cubicTo(74.0f, 61.2f, 72.6f, 66.4f, 70.8f, 71.0f)
                    close()
                }
                fillSculpture(stallion, 21f, 76f)

                // Sculptural faceted light plane along brow & upper neck
                val browFacet = Path().apply {
                    moveTo(39.4f, 22.0f)
                    lineTo(44.2f, 13.8f)
                    lineTo(49.4f, 19.6f)
                    cubicTo(46.2f, 26.8f, 39.2f, 34.4f, 24.4f, 40.6f)
                    cubicTo(25.0f, 34.4f, 31.4f, 27.6f, 39.4f, 22.0f)
                    close()
                }
                drawPath(browFacet, color = rimSheen.copy(alpha = (if (c.isWhite) 0.42f else 0.22f) * alpha), style = Fill)

                // Deep sculptural shadow plane separating head & sweeping chest
                val neckShade = Path().apply {
                    moveTo(45.2f, 42.6f)
                    cubicTo(52.4f, 48.2f, 51.4f, 60.2f, 47.4f, 69.8f)
                    lineTo(35.0f, 69.8f)
                    cubicTo(38.2f, 59.4f, 44.4f, 51.8f, 45.2f, 42.6f)
                    close()
                }
                drawPath(neckShade, color = recess.copy(alpha = (if (c.isWhite) 0.22f else 0.48f) * alpha), style = Fill)

                // Twin sweeping champagne-gold architectural mane ridges
                val maneOuter = Path().apply {
                    moveTo(55.0f, 21.8f); cubicTo(67.2f, 31.0f, 69.6f, 49.4f, 64.2f, 68.4f)
                }
                val maneInner = Path().apply {
                    moveTo(52.4f, 25.8f); cubicTo(61.8f, 34.6f, 63.6f, 50.6f, 58.6f, 68.4f)
                }
                drawPath(maneOuter, brush = goldBrush(52f, 70f), style = Stroke(2.35f, cap = StrokeCap.Round))
                drawPath(maneInner, color = gold.copy(alpha = 0.56f * alpha), style = Stroke(1.35f, cap = StrokeCap.Round))

                // Diamond-cut inlaid gold eye + crisp architectural muzzle chamfer
                val eye = Path().apply {
                    moveTo(35.2f, 30.6f); lineTo(38.4f, 28.4f)
                    lineTo(41.4f, 30.4f); lineTo(38.2f, 32.2f); close()
                }
                drawPath(eye, color = goldBright, style = Fill)
                drawLine(gold.copy(alpha = 0.80f * alpha), Offset(25.2f, 43.2f), Offset(33.4f, 41.4f), strokeWidth = 1.55f, cap = StrokeCap.Round)
                drawLine(rimSheen, Offset(30.0f, 31.0f), Offset(40.8f, 21.8f), strokeWidth = 1.85f, cap = StrokeCap.Round)

                drawGalleryPlinth(halfW = 27.5f)
            }

            PieceType.BISHOP -> {
                // Sculpted split-mitre ovoid spire with recessed gleaming gold interior bevel
                val stem = Path().apply {
                    moveTo(41.4f, 51.6f); lineTo(58.6f, 51.6f)
                    cubicTo(60.4f, 59.0f, 64.6f, 65.2f, 67.8f, 71.0f)
                    lineTo(32.2f, 71.0f)
                    cubicTo(35.4f, 65.2f, 39.6f, 59.0f, 41.4f, 51.6f)
                    close()
                }
                fillSculpture(stem, 32f, 68f)
                drawLine(gold.copy(alpha = 0.72f * alpha), Offset(50f, 55.4f), Offset(50f, 68.6f), strokeWidth = 1.5f)

                val mitre = Path().apply {
                    moveTo(50f, 17.6f)
                    cubicTo(58.4f, 22.0f, 63.4f, 27.4f, 64.4f, 31.4f)
                    // Genuine diagonal sculptural mitre slice
                    lineTo(49.2f, 40.4f)
                    lineTo(52.2f, 42.6f)
                    lineTo(64.8f, 35.0f)
                    cubicTo(65.0f, 42.2f, 62.0f, 47.6f, 57.8f, 51.6f)
                    lineTo(42.2f, 51.6f)
                    cubicTo(33.4f, 44.0f, 34.4f, 26.0f, 50f, 17.6f)
                    close()
                }
                fillSculpture(mitre, 34f, 66f)

                // Gleaming recessed champagne-gold edge inside the diagonal mitre slice
                drawLine(goldBright, Offset(49.8f, 40.4f), Offset(64.2f, 32.0f), strokeWidth = 2.25f, cap = StrokeCap.Round)
                val domeHi = Path().apply { moveTo(45.4f, 23.0f); cubicTo(39.4f, 29.6f, 39.2f, 39.6f, 42.8f, 47.2f) }
                drawPath(domeHi, rimSheen, style = Stroke(2.1f, cap = StrokeCap.Round))

                drawGalleryOrb(center = Offset(50f, 12.6f), radius = 4.0f, solidGold = true, outline = 1.65f)
                drawBrassCollar(yTop = 49.4f, halfW = 14.8f, height = 4.2f)
                drawGalleryPlinth(halfW = 27.5f)
            }

            PieceType.QUEEN -> {
                // Imperial gallery spire coronet with deep curved valleys, brass collar & 5 solid gold finials
                val column = Path().apply {
                    moveTo(35.8f, 50.6f); lineTo(64.2f, 50.6f)
                    cubicTo(64.6f, 58.2f, 67.2f, 64.8f, 70.0f, 71.0f)
                    lineTo(30.0f, 71.0f)
                    cubicTo(32.8f, 64.8f, 35.4f, 58.2f, 35.8f, 50.6f)
                    close()
                }
                fillSculpture(column, 30f, 70f)
                drawLine(rimSheen, Offset(39.6f, 56.2f), Offset(36.2f, 68.4f), strokeWidth = 2.0f, cap = StrokeCap.Round)

                // Recessed inner dark crown vault for sculptural depth
                val innerVault = Path().apply {
                    moveTo(31.8f, 44.0f); quadraticTo(50f, 27.5f, 68.2f, 44.0f); close()
                }
                drawPath(innerVault, color = recess, style = Fill)

                // Sculpted 5-point concave coronet
                val coronet = Path().apply {
                    moveTo(19.6f, 27.2f)
                    quadraticTo(27.8f, 39.2f, 32.8f, 42.8f)
                    quadraticTo(34.2f, 32.0f, 36.0f, 21.0f)
                    quadraticTo(41.2f, 34.8f, 44.4f, 39.8f)
                    quadraticTo(47.4f, 28.0f, 50.0f, 16.6f)
                    quadraticTo(52.6f, 28.0f, 55.6f, 39.8f)
                    quadraticTo(58.8f, 34.8f, 64.0f, 21.0f)
                    quadraticTo(65.8f, 32.0f, 67.2f, 42.8f)
                    quadraticTo(72.2f, 39.2f, 80.4f, 27.2f)
                    cubicTo(75.4f, 39.0f, 70.0f, 46.2f, 65.2f, 51.0f)
                    lineTo(34.8f, 51.0f)
                    cubicTo(30.0f, 46.2f, 24.6f, 39.0f, 19.6f, 27.2f)
                    close()
                }
                fillSculpture(coronet, 19f, 81f)

                // Five radial-shaded solid champagne-gold coronet finials
                val orbs = listOf(
                    Offset(19.6f, 24.6f) to 3.0f,
                    Offset(36.0f, 18.4f) to 3.2f,
                    Offset(50.0f, 13.6f) to 3.9f,
                    Offset(64.0f, 18.4f) to 3.2f,
                    Offset(80.4f, 24.6f) to 3.0f,
                )
                for ((pt, r) in orbs) {
                    drawGalleryOrb(center = pt, radius = r, solidGold = true, outline = 1.55f)
                }

                // Brushed-gold waist diadem + centered inlaid gold diamond jewel
                drawBrassCollar(yTop = 49.4f, halfW = 16.8f, height = 4.4f)
                val gem = Path().apply {
                    moveTo(50f, 58.2f); lineTo(53.4f, 62.0f)
                    lineTo(50f, 65.8f); lineTo(46.6f, 62.0f); close()
                }
                drawPath(gem, brush = goldBrush(46f, 54f), style = Fill)
                drawGalleryPlinth(halfW = 28.5f)
            }

            PieceType.KING -> {
                // Architectural Sovereign Monolith: solid brushed-gold cross, flared gallery chalice & double-gold plinth
                val column = Path().apply {
                    moveTo(35.0f, 50.8f); lineTo(65.0f, 50.8f)
                    cubicTo(65.6f, 58.4f, 68.0f, 65.0f, 70.8f, 71.0f)
                    lineTo(29.2f, 71.0f)
                    cubicTo(32.0f, 65.0f, 34.4f, 58.4f, 35.0f, 50.8f)
                    close()
                }
                fillSculpture(column, 29f, 71f)
                drawLine(gold.copy(alpha = 0.78f * alpha), Offset(50f, 55.0f), Offset(50f, 68.6f), strokeWidth = 1.9f)
                drawLine(rimSheen, Offset(38.8f, 56.4f), Offset(35.4f, 68.4f), strokeWidth = 2.1f, cap = StrokeCap.Round)

                // Sculpted brushed-gold architectural Sovereign Cross atop a gold orb
                val cross = Path().apply {
                    moveTo(47.4f, 7.0f); lineTo(52.6f, 7.0f); lineTo(52.0f, 12.6f)
                    lineTo(57.8f, 12.0f); lineTo(57.8f, 16.6f); lineTo(52.0f, 16.0f)
                    lineTo(52.4f, 22.8f); lineTo(47.6f, 22.8f); lineTo(48.0f, 16.0f)
                    lineTo(42.2f, 16.6f); lineTo(42.2f, 12.0f); lineTo(48.0f, 12.6f)
                    close()
                }
                drawPath(cross, brush = goldBrush(42f, 58f), style = Fill)
                drawPath(cross, strokeCol, style = Stroke(1.65f, join = StrokeJoin.Round))
                drawGalleryOrb(center = Offset(50f, 23.6f), radius = 3.5f, solidGold = true, outline = 1.55f)

                // Flared gallery crown chalice with crisp vertical champagne-gold spine
                val chalice = Path().apply {
                    moveTo(26.8f, 31.2f)
                    quadraticTo(50f, 21.8f, 73.2f, 31.2f)
                    cubicTo(73.4f, 41.2f, 68.6f, 47.4f, 64.8f, 51.4f)
                    lineTo(35.2f, 51.4f)
                    cubicTo(31.4f, 47.4f, 26.6f, 41.2f, 26.8f, 31.2f)
                    close()
                }
                fillSculpture(chalice, 26f, 74f)
                drawLine(brush = goldBrush(48f, 52f), start = Offset(50f, 27.6f), end = Offset(50f, 49.0f), strokeWidth = 2.25f, cap = StrokeCap.Round)
                val crownRim = Path().apply { moveTo(31.8f, 45.2f); quadraticTo(50f, 41.6f, 68.2f, 45.2f) }
                drawPath(crownRim, gold.copy(alpha = 0.85f * alpha), style = Stroke(1.75f, cap = StrokeCap.Round))
                val crownHi = Path().apply { moveTo(32.2f, 32.0f); cubicTo(29.8f, 36.2f, 30.8f, 41.6f, 34.4f, 46.0f) }
                drawPath(crownHi, rimSheen, style = Stroke(2.15f, cap = StrokeCap.Round))

                drawBrassCollar(yTop = 49.4f, halfW = 17.8f, height = 4.6f)
                drawGalleryPlinth(halfW = 29f, sovereignDoubleGold = true)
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
