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
 * Museum-grade 1849 Jaques / House of Staunton Collector Series chessmen for the Walnut table.
 *
 * Crafted with 6-stop lathe-turned cylindrical wood shaders (antique English boxwood for White,
 * hand-rubbed roasted rosewood/walnut for Black), radial-shaded finials, triple-tiered weighted
 * pedestals, genuine open-mitered Bishop geometry, and a Parthenon-sculpted stallion Knight.
 */
internal object ClassicStauntonPieces {

    fun DrawScope.drawWalnutCollectorStaunton(type: PieceType, c: PieceColors, alpha: Float) {
        val sw = 2.15f
        val strokeCol = c.stroke.copy(alpha = alpha)
        val deepShadow = (if (c.isWhite) Color(0xFF9F7747) else Color(0xFF100703)).copy(alpha = (if (c.isWhite) 0.45f else 0.72f) * alpha)
        val warmGroove = (if (c.isWhite) Color(0xFFAE834E) else Color(0xFFC99D68)).copy(alpha = (if (c.isWhite) 0.78f else 0.62f) * alpha)
        val sheen = (if (c.isWhite) Color(0xFFFFFEFA) else Color(0xFFF3CFA0)).copy(alpha = (if (c.isWhite) 0.76f else 0.36f) * alpha)
        val goldInlay = Color(0xFFE0B462).copy(alpha = 0.94f * alpha)

        // 6-stop lathe-turned cylindrical hardwood shader simulating studio key-light + warm rim bounce
        fun woodBrush(leftX: Float, rightX: Float): Brush {
            val stops = if (c.isWhite) {
                arrayOf(
                    0.00f to Color(0xFFE6CFA9).copy(alpha = alpha),
                    0.22f to Color(0xFFFFFDF7).copy(alpha = alpha),
                    0.46f to Color(0xFFF7E9CF).copy(alpha = alpha),
                    0.76f to Color(0xFFD5B380).copy(alpha = alpha),
                    0.92f to Color(0xFFBC925B).copy(alpha = alpha),
                    1.00f to Color(0xFFD7B685).copy(alpha = alpha),
                )
            } else {
                arrayOf(
                    0.00f to Color(0xFF492917).copy(alpha = alpha),
                    0.22f to Color(0xFF6E4327).copy(alpha = alpha),
                    0.46f to Color(0xFF402313).copy(alpha = alpha),
                    0.76f to Color(0xFF251209).copy(alpha = alpha),
                    0.92f to Color(0xFF150904).copy(alpha = alpha),
                    1.00f to Color(0xFF391F11).copy(alpha = alpha),
                )
            }
            return Brush.horizontalGradient(colorStops = stops, startX = leftX, endX = rightX)
        }

        // 3D radial-shaded turned wooden sphere (Pawn head, Bishop finial, Queen pearls, King orb)
        fun drawTurnedSphere(center: Offset, radius: Float, outlineWidth: Float = 2.0f) {
            val hiCenter = Offset(center.x - radius * 0.32f, center.y - radius * 0.32f)
            val colors = if (c.isWhite) {
                listOf(
                    Color(0xFFFFFFFF).copy(alpha = alpha),
                    Color(0xFFF9EED8).copy(alpha = alpha),
                    Color(0xFFD8B785).copy(alpha = alpha),
                    Color(0xFFB78C56).copy(alpha = alpha),
                )
            } else {
                listOf(
                    Color(0xFF835434).copy(alpha = alpha),
                    Color(0xFF4C2B17).copy(alpha = alpha),
                    Color(0xFF281309).copy(alpha = alpha),
                    Color(0xFF130803).copy(alpha = alpha),
                )
            }
            drawCircle(
                brush = Brush.radialGradient(colors = colors, center = hiCenter, radius = radius * 1.48f),
                radius = radius,
                center = center,
            )
            // Crisp specular pinprick catchlight on lacquered wood
            drawCircle(
                color = sheen.copy(alpha = (if (c.isWhite) 0.82f else 0.48f) * alpha),
                radius = (radius * 0.24f).coerceAtLeast(0.85f),
                center = Offset(center.x - radius * 0.34f, center.y - radius * 0.34f),
            )
            drawCircle(strokeCol, radius = radius, center = center, style = Stroke(outlineWidth))
        }

        fun fillLathe(path: Path, leftX: Float, rightX: Float, outline: Float = sw) {
            drawPath(path, brush = woodBrush(leftX, rightX), style = Fill)
            drawPath(path, color = strokeCol, style = Stroke(width = outline, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }

        // Turned horizontal torus ring (neck collars & pedestal moldings) with top specular lip
        fun drawTurnedCollar(yTop: Float, halfW: Float, height: Float, outline: Float = 1.9f) {
            val left = 50f - halfW
            val right = 50f + halfW
            val cr = CornerRadius(height * 0.5f, height * 0.5f)
            drawRoundRect(
                brush = woodBrush(left, right),
                topLeft = Offset(left, yTop),
                size = Size(halfW * 2f, height),
                cornerRadius = cr,
            )
            drawLine(
                color = sheen.copy(alpha = (if (c.isWhite) 0.68f else 0.36f) * alpha),
                start = Offset(left + 3.5f, yTop + height * 0.30f),
                end = Offset(50f + halfW * 0.28f, yTop + height * 0.30f),
                strokeWidth = 1.25f,
                cap = StrokeCap.Round,
            )
            drawRoundRect(
                color = strokeCol,
                topLeft = Offset(left, yTop),
                size = Size(halfW * 2f, height),
                cornerRadius = cr,
                style = Stroke(outline),
            )
        }

        // Triple-tiered heirloom Collector Staunton weighted pedestal
        fun drawCollectorPedestal(halfW: Float, goldEmbossedRim: Boolean = false) {
            // Tier 1: Curved concave scotia shoulder transitioning out of the stem
            val scotia = Path().apply {
                val topW = halfW - 9.5f
                val midW = halfW - 4.0f
                moveTo(50f - topW, 67.2f)
                lineTo(50f + topW, 67.2f)
                quadraticTo(50f + topW + 1.2f, 70.6f, 50f + midW, 72.2f)
                lineTo(50f - midW, 72.2f)
                quadraticTo(50f - topW - 1.2f, 70.6f, 50f - topW, 67.2f)
                close()
            }
            fillLathe(scotia, 50f - halfW, 50f + halfW, outline = 1.85f)

            // Tier 2: Crisp convex torus bead collar
            drawTurnedCollar(yTop = 71.4f, halfW = halfW - 2.6f, height = 4.6f, outline = 1.85f)

            // Tier 3: Broad weighted ogee plinth with recessed lathe groove
            val plinth = Path().apply {
                moveTo(50f - halfW + 2.2f, 75.8f)
                lineTo(50f + halfW - 2.2f, 75.8f)
                cubicTo(50f + halfW + 0.6f, 77.6f, 50f + halfW + 0.4f, 82.6f, 50f + halfW - 0.8f, 85.4f)
                lineTo(50f - halfW + 0.8f, 85.4f)
                cubicTo(50f - halfW - 0.4f, 82.6f, 50f - halfW - 0.6f, 77.6f, 50f - halfW + 2.2f, 75.8f)
                close()
            }
            fillLathe(plinth, 50f - halfW, 50f + halfW, outline = 2.15f)

            // Satin rim highlight along upper-left edge of plinth
            drawLine(
                color = sheen.copy(alpha = (if (c.isWhite) 0.65f else 0.34f) * alpha),
                start = Offset(50f - halfW + 4.5f, 77.7f),
                end = Offset(50f + halfW * 0.22f, 77.7f),
                strokeWidth = 1.35f,
                cap = StrokeCap.Round,
            )

            // Signature turned base groove (warm antique gold embossed line on the King!)
            val grooveCol = if (goldEmbossedRim) goldInlay else warmGroove
            drawLine(
                color = grooveCol,
                start = Offset(50f - halfW + 4.2f, 81.4f),
                end = Offset(50f + halfW - 4.2f, 81.4f),
                strokeWidth = if (goldEmbossedRim) 2.0f else 1.45f,
                cap = StrokeCap.Round,
            )
            // Cast underside lip shadow anchoring weight to the board
            drawLine(
                color = deepShadow,
                start = Offset(50f - halfW + 3.0f, 84.1f),
                end = Offset(50f + halfW - 3.0f, 84.1f),
                strokeWidth = 1.2f,
                cap = StrokeCap.Round,
            )
        }

        when (type) {
            PieceType.PAWN -> {
                // Graceful concave baluster stem
                val stem = Path().apply {
                    moveTo(43.4f, 43.2f); lineTo(56.6f, 43.2f)
                    cubicTo(57.2f, 53.0f, 62.5f, 61.5f, 66.2f, 68.0f)
                    lineTo(33.8f, 68.0f)
                    cubicTo(37.5f, 61.5f, 42.8f, 53.0f, 43.4f, 43.2f)
                    close()
                }
                fillLathe(stem, 33f, 67f)
                // Curved lacquer highlight ribbon along left contour of stem
                val hi = Path().apply {
                    moveTo(45.6f, 47.0f)
                    cubicTo(44.2f, 54.5f, 40.8f, 61.5f, 38.2f, 65.8f)
                }
                drawPath(hi, sheen, style = Stroke(2.1f, cap = StrokeCap.Round))

                // Double-beaded Jaques drip collar beneath the head
                drawTurnedCollar(yTop = 40.0f, halfW = 15.2f, height = 4.6f, outline = 1.9f)
                drawTurnedCollar(yTop = 37.2f, halfW = 9.8f, height = 3.4f, outline = 1.65f)

                // Turned 3D satin spherical head
                drawTurnedSphere(center = Offset(50f, 26.8f), radius = 11.8f, outlineWidth = sw)
                drawCollectorPedestal(halfW = 24.5f)
            }

            PieceType.ROOK -> {
                // Gently tapering classical column shaft with fluted lacquer highlight
                val column = Path().apply {
                    moveTo(35.8f, 39.2f); lineTo(64.2f, 39.2f)
                    cubicTo(64.2f, 51.0f, 66.5f, 61.0f, 68.5f, 68.0f)
                    lineTo(31.5f, 68.0f)
                    cubicTo(33.5f, 61.0f, 35.8f, 51.0f, 35.8f, 39.2f)
                    close()
                }
                fillLathe(column, 31f, 69f)

                // Subtle recessed masonry/lathe shadow bands on shaft
                drawLine(deepShadow, Offset(36.5f, 42.5f), Offset(63.5f, 42.5f), strokeWidth = 1.8f)
                drawLine(sheen, Offset(40.8f, 44.5f), Offset(38.8f, 65.5f), strokeWidth = 2.6f, cap = StrokeCap.Round)
                drawLine(warmGroove.copy(alpha = 0.50f * alpha), Offset(56.5f, 44.5f), Offset(58.5f, 65.5f), strokeWidth = 1.3f, cap = StrokeCap.Round)

                // Corbelled neck molding & beveled collar beneath the parapet
                drawTurnedCollar(yTop = 35.8f, halfW = 16.5f, height = 4.4f, outline = 1.9f)

                // Recessed inner battlement shadows behind the crenellation notches for real 3D turret depth!
                drawRect(
                    color = deepShadow.copy(alpha = (if (c.isWhite) 0.62f else 0.85f) * alpha),
                    topLeft = Offset(33.5f, 20.5f),
                    size = Size(33f, 8.5f),
                )

                // Iconic 1849 Jaques Collector 3-merlon turret parapet
                val turret = Path().apply {
                    moveTo(25.2f, 17.6f)
                    lineTo(35.4f, 17.6f); lineTo(35.4f, 26.2f)
                    lineTo(44.2f, 26.2f); lineTo(44.2f, 17.6f)
                    lineTo(55.8f, 17.6f); lineTo(55.8f, 26.2f)
                    lineTo(64.6f, 26.2f); lineTo(64.6f, 17.6f)
                    lineTo(74.8f, 17.6f)
                    lineTo(74.8f, 31.8f)
                    quadraticTo(71.5f, 35.5f, 66.2f, 36.6f)
                    lineTo(33.8f, 36.6f)
                    quadraticTo(28.5f, 35.5f, 25.2f, 31.8f)
                    close()
                }
                fillLathe(turret, 25f, 75f)
                // Crisp beveled parapet cornice molding + sunlit merlon caps
                drawLine(warmGroove, Offset(28.0f, 31.6f), Offset(72.0f, 31.6f), strokeWidth = 1.75f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(27.5f, 19.6f), Offset(33.6f, 19.6f), strokeWidth = 1.5f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(46.2f, 19.6f), Offset(53.4f, 19.6f), strokeWidth = 1.5f, cap = StrokeCap.Round)
                drawLine(sheen, Offset(28.5f, 29.4f), Offset(55.0f, 29.4f), strokeWidth = 1.4f, cap = StrokeCap.Round)

                drawCollectorPedestal(halfW = 28f)
            }

            PieceType.KNIGHT -> {
                // Masterpiece Elgin Marbles / Parthenon-inspired House of Staunton Collector Stallion!
                // Rear pricked ear (drawn behind the head with slightly deeper wood tone for 3D parallax)
                val rearEar = Path().apply {
                    moveTo(49.5f, 19.5f); lineTo(56.2f, 11.4f); lineTo(59.4f, 20.6f); close()
                }
                drawPath(rearEar, color = (if (c.isWhite) Color(0xFFD5B380) else Color(0xFF281309)).copy(alpha = alpha), style = Fill)
                drawPath(rearEar, strokeCol, style = Stroke(1.9f, join = StrokeJoin.Round))

                // Scalloped Parthenon stallion silhouette: arched Roman neck, proud chest, sculpted jaw & muzzle
                val horse = Path().apply {
                    moveTo(29.0f, 68.4f)
                    // Muscular arched chest curving into throat latch
                    cubicTo(29.8f, 56.8f, 40.5f, 51.5f, 44.2f, 43.2f)
                    // Deep jaw recess & curved chin tuck
                    quadraticTo(38.2f, 46.8f, 32.5f, 48.2f)
                    // Parted mouth & expressive tapered muzzle
                    cubicTo(25.2f, 49.4f, 19.8f, 45.2f, 20.8f, 39.2f)
                    cubicTo(21.8f, 33.4f, 28.4f, 27.6f, 36.8f, 22.6f)
                    // Subtle brow ridge into alert front ear
                    quadraticTo(39.4f, 20.6f, 41.2f, 18.8f)
                    lineTo(43.2f, 10.8f)
                    lineTo(49.8f, 17.8f)
                    // Crown crest curving into scalloped Parthenon carved mane locks!
                    cubicTo(56.5f, 19.2f, 62.0f, 21.8f, 66.2f, 25.4f)
                    lineTo(64.8f, 27.4f)
                    quadraticTo(71.5f, 30.8f, 73.2f, 35.8f)
                    lineTo(70.8f, 37.2f)
                    quadraticTo(76.2f, 42.2f, 75.8f, 48.0f)
                    lineTo(73.2f, 49.2f)
                    quadraticTo(76.8f, 55.2f, 74.6f, 61.5f)
                    quadraticTo(73.4f, 65.2f, 71.2f, 68.4f)
                    close()
                }
                fillLathe(horse, 20f, 77f)

                // Deeply sculpted neck hollow & throat shadow giving dramatic 3D carving relief
                val throatShade = Path().apply {
                    moveTo(43.5f, 42.8f)
                    cubicTo(45.5f, 50.5f, 37.5f, 57.0f, 33.2f, 66.8f)
                    lineTo(41.5f, 66.8f)
                    cubicTo(46.0f, 58.2f, 52.0f, 50.2f, 49.2f, 42.0f)
                    close()
                }
                drawPath(throatShade, color = deepShadow.copy(alpha = (if (c.isWhite) 0.24f else 0.44f) * alpha), style = Fill)

                // Sculpted Parthian mane valley + 6 chiseled S-curved mane locks
                val maneValley = Path().apply {
                    moveTo(54.2f, 20.2f)
                    cubicTo(63.8f, 29.8f, 66.2f, 48.0f, 61.0f, 66.5f)
                }
                drawPath(maneValley, deepShadow, style = Stroke(3.2f, cap = StrokeCap.Round))
                drawPath(maneValley, warmGroove, style = Stroke(1.65f, cap = StrokeCap.Round))

                val locks = listOf(
                    Triple(Offset(58.5f, 24.5f), Offset(63.8f, 25.2f), Offset(67.2f, 27.6f)),
                    Triple(Offset(61.4f, 31.8f), Offset(67.5f, 33.0f), Offset(71.4f, 36.0f)),
                    Triple(Offset(63.4f, 39.8f), Offset(69.5f, 41.2f), Offset(73.4f, 44.5f)),
                    Triple(Offset(63.8f, 48.2f), Offset(69.8f, 49.6f), Offset(73.2f, 53.0f)),
                    Triple(Offset(62.8f, 56.5f), Offset(68.2f, 58.0f), Offset(71.4f, 61.2f)),
                )
                for ((p0, ctrl, p2) in locks) {
                    val lockPath = Path().apply { moveTo(p0.x, p0.y); quadraticTo(ctrl.x, ctrl.y, p2.x, p2.y) }
                    drawPath(lockPath, warmGroove, style = Stroke(1.55f, cap = StrokeCap.Round))
                }

                // Sculpted cheekbone arc, inner ear carve, parted mouth cleft, nostril & glossy almond eye
                val innerEar = Path().apply { moveTo(44.2f, 14.5f); lineTo(46.8f, 19.2f) }
                drawPath(innerEar, warmGroove, style = Stroke(1.45f, cap = StrokeCap.Round))

                val cheekArc = Path().apply {
                    moveTo(39.8f, 35.8f)
                    quadraticTo(45.5f, 39.8f, 44.0f, 45.2f)
                }
                drawPath(cheekArc, warmGroove, style = Stroke(1.6f, cap = StrokeCap.Round))

                // Parted lower lip & flared nostril
                drawLine(strokeCol.copy(alpha = 0.88f * alpha), Offset(22.2f, 44.0f), Offset(31.8f, 42.2f), strokeWidth = 1.65f, cap = StrokeCap.Round)
                drawOval(strokeCol.copy(alpha = 0.88f * alpha), Offset(24.0f, 37.8f), Size(3.6f, 2.4f))

                // Brow arch + almond eye + satin catchlight
                val brow = Path().apply { moveTo(34.8f, 27.6f); quadraticTo(38.5f, 25.8f, 42.0f, 27.8f) }
                drawPath(brow, warmGroove, style = Stroke(1.5f, cap = StrokeCap.Round))
                drawOval(strokeCol, Offset(35.8f, 28.4f), Size(4.8f, 3.3f))
                drawCircle(sheen, radius = 0.95f, center = Offset(37.4f, 29.5f))

                // Glossy wood-lacquer highlight sweeping down nose bridge and arched shoulder
                drawLine(sheen, Offset(29.8f, 31.2f), Offset(39.8f, 22.8f), strokeWidth = 1.9f, cap = StrokeCap.Round)
                val chestSheen = Path().apply {
                    moveTo(49.0f, 34.5f); cubicTo(52.5f, 44.0f, 50.5f, 56.5f, 46.5f, 65.5f)
                }
                drawPath(chestSheen, sheen.copy(alpha = (if (c.isWhite) 0.56f else 0.28f) * alpha), style = Stroke(2.2f, cap = StrokeCap.Round))

                // Broad Collector pedestal collar & weighted base
                drawTurnedCollar(yTop = 65.8f, halfW = 21.8f, height = 4.0f, outline = 1.85f)
                drawCollectorPedestal(halfW = 28f)
            }

            PieceType.BISHOP -> {
                // Slender concave baluster stem
                val stem = Path().apply {
                    moveTo(41.8f, 50.8f); lineTo(58.2f, 50.8f)
                    cubicTo(59.8f, 57.5f, 64.5f, 63.0f, 67.8f, 68.0f)
                    lineTo(32.2f, 68.0f)
                    cubicTo(35.5f, 63.0f, 40.2f, 57.5f, 41.8f, 50.8f)
                    close()
                }
                fillLathe(stem, 32f, 68f)

                // Authentic open-mitered Jaques Collector ovoid mitre (real carved V-notch in right contour!)
                val mitre = Path().apply {
                    moveTo(50f, 17.6f)
                    // Right upper dome curving down to the open mitre upper lip
                    cubicTo(57.2f, 20.6f, 62.2f, 25.0f, 63.8f, 28.8f)
                    // Deep carved diagonal mitre cleft plunging inward!
                    lineTo(48.8f, 38.6f)
                    lineTo(52.2f, 41.0f)
                    lineTo(65.0f, 32.8f)
                    // Lower right contour sweeping cleanly down to neck collar
                    cubicTo(65.6f, 40.2f, 62.8f, 46.5f, 58.2f, 50.6f)
                    lineTo(41.8f, 50.6f)
                    // Smooth unbroken left mitre dome
                    cubicTo(33.5f, 42.6f, 34.8f, 25.2f, 50f, 17.6f)
                    close()
                }
                fillLathe(mitre, 33f, 67f)

                // Recessed warm wood shadow tucked inside the carved open mitre cleft
                drawLine(deepShadow, Offset(49.8f, 38.4f), Offset(63.4f, 29.8f), strokeWidth = 2.0f, cap = StrokeCap.Round)
                // Glossy specular wood highlight curving down the left mitre dome & baluster stem
                val domeHi = Path().apply {
                    moveTo(45.0f, 22.8f); cubicTo(39.4f, 29.0f, 38.8f, 38.5f, 42.2f, 46.2f)
                }
                drawPath(domeHi, sheen, style = Stroke(2.3f, cap = StrokeCap.Round))
                drawLine(sheen.copy(alpha = (if (c.isWhite) 0.62f else 0.30f) * alpha), Offset(43.5f, 55.2f), Offset(37.5f, 65.5f), strokeWidth = 1.9f, cap = StrokeCap.Round)

                // Turned finial button seated on a crisp tiny collar bead
                drawTurnedCollar(yTop = 16.0f, halfW = 5.4f, height = 2.8f, outline = 1.55f)
                drawTurnedSphere(center = Offset(50f, 12.2f), radius = 4.3f, outlineWidth = 1.9f)

                // Signature broad double Collector collar rings
                drawTurnedCollar(yTop = 48.4f, halfW = 15.8f, height = 4.6f, outline = 1.9f)
                drawTurnedCollar(yTop = 52.6f, halfW = 11.4f, height = 3.2f, outline = 1.65f)
                drawCollectorPedestal(halfW = 28f)
            }

            PieceType.QUEEN -> {
                // Tall stately baluster waist beneath the coronet
                val waist = Path().apply {
                    moveTo(36.2f, 48.0f); lineTo(63.8f, 48.0f)
                    cubicTo(63.5f, 56.0f, 66.2f, 62.5f, 68.8f, 68.0f)
                    lineTo(31.2f, 68.0f)
                    cubicTo(33.8f, 62.5f, 36.5f, 56.0f, 36.2f, 48.0f)
                    close()
                }
                fillLathe(waist, 31f, 69f)
                drawLine(sheen, Offset(40.2f, 53.5f), Offset(37.2f, 65.6f), strokeWidth = 2.3f, cap = StrokeCap.Round)

                // Subtle inner coronet velvet dome peeking behind the scalloped crown arches
                val innerDome = Path().apply {
                    moveTo(31.5f, 42.0f)
                    quadraticTo(50f, 25.0f, 68.5f, 42.0f)
                    close()
                }
                drawPath(innerDome, color = (if (c.isWhite) Color(0xFFD6B582) else Color(0xFF211008)).copy(alpha = alpha), style = Fill)
                drawPath(innerDome, strokeCol, style = Stroke(1.65f))

                // Graceful 5-point Collector coronet with deeply scooped concave arches
                val coronet = Path().apply {
                    moveTo(19.2f, 26.8f)
                    quadraticTo(27.5f, 38.8f, 32.0f, 42.2f)
                    quadraticTo(33.5f, 31.8f, 35.4f, 20.6f)
                    quadraticTo(40.8f, 34.5f, 44.0f, 39.2f)
                    quadraticTo(47.2f, 28.0f, 50.0f, 16.6f)
                    quadraticTo(52.8f, 28.0f, 56.0f, 39.2f)
                    quadraticTo(59.2f, 34.5f, 64.6f, 20.6f)
                    quadraticTo(66.5f, 31.8f, 68.0f, 42.2f)
                    quadraticTo(72.5f, 38.8f, 80.8f, 26.8f)
                    cubicTo(76.2f, 37.8f, 70.2f, 44.8f, 65.5f, 49.0f)
                    lineTo(34.5f, 49.0f)
                    cubicTo(29.8f, 44.8f, 23.8f, 37.8f, 19.2f, 26.8f)
                    close()
                }
                fillLathe(coronet, 19f, 81f)

                // Curved diadem groove & 5 radial-shaded Collector coronet pearls!
                val diadem = Path().apply { moveTo(34.0f, 44.4f); quadraticTo(50f, 41.2f, 66.0f, 44.4f) }
                drawPath(diadem, warmGroove, style = Stroke(1.75f, cap = StrokeCap.Round))
                val pearls = listOf(
                    Offset(19.2f, 24.4f) to 3.2f,
                    Offset(35.4f, 18.2f) to 3.4f,
                    Offset(50.0f, 13.8f) to 3.8f,
                    Offset(64.6f, 18.2f) to 3.4f,
                    Offset(80.8f, 24.4f) to 3.2f,
                )
                for ((pt, r) in pearls) {
                    drawTurnedSphere(center = pt, radius = r, outlineWidth = 1.75f)
                }

                // Double lathe-turned Queen neck collars + triple pedestal
                drawTurnedCollar(yTop = 47.0f, halfW = 18.4f, height = 4.8f, outline = 1.95f)
                drawTurnedCollar(yTop = 51.6f, halfW = 13.8f, height = 3.2f, outline = 1.65f)
                drawCollectorPedestal(halfW = 28.5f)
            }

            PieceType.KING -> {
                // Stately baluster shaft beneath the King's collars
                val shaft = Path().apply {
                    moveTo(36.0f, 49.2f); lineTo(64.0f, 49.2f)
                    cubicTo(64.2f, 56.8f, 66.6f, 62.8f, 69.0f, 68.0f)
                    lineTo(31.0f, 68.0f)
                    cubicTo(33.4f, 62.8f, 35.8f, 56.8f, 36.0f, 49.2f)
                    close()
                }
                fillLathe(shaft, 31f, 69f)
                drawLine(sheen, Offset(39.8f, 54.0f), Offset(37.2f, 65.5f), strokeWidth = 2.4f, cap = StrokeCap.Round)

                // Authentic flared 1849 Jaques Croix Formée atop a turned orb finial!
                val cross = Path().apply {
                    moveTo(46.8f, 6.8f); lineTo(53.2f, 6.8f)
                    quadraticTo(51.8f, 10.2f, 51.6f, 12.2f)
                    lineTo(58.0f, 11.2f); lineTo(58.0f, 16.4f); lineTo(51.6f, 15.4f)
                    lineTo(52.2f, 21.8f); lineTo(47.8f, 21.8f); lineTo(48.4f, 15.4f)
                    lineTo(42.0f, 16.4f); lineTo(42.0f, 11.2f); lineTo(48.4f, 12.2f)
                    quadraticTo(48.2f, 10.2f, 46.8f, 6.8f)
                    close()
                }
                fillLathe(cross, 42f, 58f, outline = 1.85f)
                // Turned orb & collar supporting the cross
                drawTurnedSphere(center = Offset(50f, 23.2f), radius = 3.8f, outlineWidth = 1.7f)

                // Sculpted flared royal Staunton crown bell
                val crown = Path().apply {
                    moveTo(50f, 27.6f)
                    cubicTo(42.5f, 22.8f, 24.8f, 23.8f, 24.4f, 36.2f)
                    cubicTo(24.2f, 43.2f, 29.8f, 47.4f, 34.4f, 50.0f)
                    lineTo(65.6f, 50.0f)
                    cubicTo(70.2f, 47.4f, 75.8f, 43.2f, 75.6f, 36.2f)
                    cubicTo(75.2f, 23.8f, 57.5f, 22.8f, 50f, 27.6f)
                    close()
                }
                fillLathe(crown, 24f, 76f)

                // Sculpted central vertical crown facet, brow band & curved lacquer specular highlight
                drawLine(warmGroove, Offset(50f, 28.4f), Offset(50f, 46.2f), strokeWidth = 1.85f, cap = StrokeCap.Round)
                val browArc = Path().apply { moveTo(31.5f, 44.2f); quadraticTo(50f, 40.4f, 68.5f, 44.2f) }
                drawPath(browArc, warmGroove, style = Stroke(1.9f, cap = StrokeCap.Round))
                val crownHi = Path().apply {
                    moveTo(31.8f, 29.8f); cubicTo(28.4f, 33.8f, 28.8f, 40.2f, 33.2f, 44.4f)
                }
                drawPath(crownHi, sheen, style = Stroke(2.2f, cap = StrokeCap.Round))

                // Dramatic overhanging double Collector King collars + gold-embossed triple pedestal!
                drawTurnedCollar(yTop = 48.0f, halfW = 19.6f, height = 5.0f, outline = 1.95f)
                drawTurnedCollar(yTop = 52.8f, halfW = 14.5f, height = 3.4f, outline = 1.7f)
                drawCollectorPedestal(halfW = 29f, goldEmbossedRim = true)
            }
        }
    }
}
