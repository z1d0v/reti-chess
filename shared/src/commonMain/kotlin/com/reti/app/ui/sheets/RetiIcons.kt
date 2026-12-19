package com.reti.app.ui.sheets

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom crisp 24dp hairline icon set in the Capstan/Koanoto geometric line style.
 * Eliminates the heavy 50 MB `material-icons-extended` dependency so builds stay tiny and instant.
 */
object RetiIcons {

    private fun lineIcon(name: String, builder: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(builder).build()

    private val stroke = SolidColor(Color.Black)

    val Add: ImageVector by lazy {
        lineIcon("Add") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }
    }

    val Check: ImageVector by lazy {
        lineIcon("Check") {
            path(stroke = stroke, strokeLineWidth = 2.1f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 12.5f); lineTo(9.5f, 17.5f); lineTo(19.5f, 6.5f)
            }
        }
    }

    val Tables: ImageVector by lazy {
        lineIcon("Tables") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 4f); lineTo(10.5f, 4f); lineTo(10.5f, 10.5f); lineTo(4f, 10.5f); close()
                moveTo(13.5f, 4f); lineTo(20f, 4f); lineTo(20f, 10.5f); lineTo(13.5f, 10.5f); close()
                moveTo(4f, 13.5f); lineTo(10.5f, 13.5f); lineTo(10.5f, 20f); lineTo(4f, 20f); close()
                moveTo(13.5f, 13.5f); lineTo(20f, 13.5f); lineTo(20f, 20f); lineTo(13.5f, 20f); close()
            }
        }
    }

    val Undo: ImageVector by lazy {
        lineIcon("Undo") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 7f); lineTo(4.5f, 11.5f); lineTo(9f, 16f)
                moveTo(5f, 11.5f); lineTo(14.5f, 11.5f)
                curveTo(17.8f, 11.5f, 19.5f, 13.4f, 19.5f, 16.2f)
                curveTo(19.5f, 17.7f, 18.8f, 18.8f, 17.8f, 19.4f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lineIcon("ChevronRight") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9.5f, 6.5f); lineTo(15f, 12f); lineTo(9.5f, 17.5f)
            }
        }
    }

    val Settings: ImageVector by lazy {
        lineIcon("Settings") {
            // Clean 3-slider minimalist settings glyph (Capstan style)
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
            }
            path(fill = stroke) {
                // Small solid knob dots on each rail (two half-arcs per circle for crisp rendering)
                moveTo(7.5f, 7f); arcTo(2f, 2f, 0f, false, true, 11.5f, 7f); arcTo(2f, 2f, 0f, false, true, 7.5f, 7f); close()
                moveTo(13.5f, 12f); arcTo(2f, 2f, 0f, false, true, 17.5f, 12f); arcTo(2f, 2f, 0f, false, true, 13.5f, 12f); close()
                moveTo(8.5f, 17f); arcTo(2f, 2f, 0f, false, true, 12.5f, 17f); arcTo(2f, 2f, 0f, false, true, 8.5f, 17f); close()
            }
        }
    }

    val ZenEnter: ImageVector by lazy {
        lineIcon("ZenEnter") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 9f); lineTo(4.5f, 4.5f); lineTo(9f, 4.5f)
                moveTo(15f, 4.5f); lineTo(19.5f, 4.5f); lineTo(19.5f, 9f)
                moveTo(19.5f, 15f); lineTo(19.5f, 19.5f); lineTo(15f, 19.5f)
                moveTo(9f, 19.5f); lineTo(4.5f, 19.5f); lineTo(4.5f, 15f)
            }
        }
    }

    val ZenExit: ImageVector by lazy {
        lineIcon("ZenExit") {
            path(stroke = stroke, strokeLineWidth = 1.85f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(9f, 4.5f); lineTo(9f, 9f); lineTo(4.5f, 9f)
                moveTo(19.5f, 9f); lineTo(15f, 9f); lineTo(15f, 4.5f)
                moveTo(15f, 19.5f); lineTo(15f, 15f); lineTo(19.5f, 15f)
                moveTo(4.5f, 15f); lineTo(9f, 15f); lineTo(9f, 19.5f)
            }
        }
    }

    val Rematch: ImageVector by lazy {
        lineIcon("Rematch") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(19f, 11.5f)
                arcTo(7f, 7f, 0f, true, true, 16.5f, 6.2f)
                moveTo(17f, 3.8f); lineTo(17.2f, 7.6f); lineTo(13.4f, 7.4f)
            }
        }
    }

    val Trophy: ImageVector by lazy {
        lineIcon("Trophy") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Cup bowl
                moveTo(7.5f, 4.5f); lineTo(16.5f, 4.5f)
                lineTo(16f, 10.5f)
                curveTo(15.7f, 13.2f, 14f, 14.8f, 12f, 14.8f)
                curveTo(10f, 14.8f, 8.3f, 13.2f, 8f, 10.5f)
                close()
                // Left & right handles
                moveTo(7.6f, 6.2f); lineTo(4.8f, 6.2f)
                curveTo(4.8f, 9.4f, 6.1f, 10.8f, 8.1f, 10.8f)
                moveTo(16.4f, 6.2f); lineTo(19.2f, 6.2f)
                curveTo(19.2f, 9.4f, 17.9f, 10.8f, 15.9f, 10.8f)
                // Stem & base
                moveTo(12f, 14.8f); lineTo(12f, 19f)
                moveTo(8.2f, 19.2f); lineTo(15.8f, 19.2f)
            }
        }
    }

    val Computer: ImageVector by lazy {
        lineIcon("Computer") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4.5f, 5.5f); lineTo(19.5f, 5.5f); lineTo(19.5f, 15.2f); lineTo(4.5f, 15.2f); close()
                moveTo(12f, 15.2f); lineTo(12f, 19f)
                moveTo(8.5f, 19f); lineTo(15.5f, 19f)
            }
        }
    }

    val PassPlay: ImageVector by lazy {
        lineIcon("PassPlay") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Two subtle minimalist busts side-by-side
                moveTo(6.5f, 9f); arcTo(2.5f, 2.5f, 0f, true, true, 11.5f, 9f); arcTo(2.5f, 2.5f, 0f, true, true, 6.5f, 9f)
                moveTo(4f, 18.8f); curveTo(4.5f, 15.5f, 6.5f, 14f, 9f, 14f); curveTo(11.5f, 14f, 13.5f, 15.5f, 14f, 18.8f)
                moveTo(13.8f, 9.6f); arcTo(2.1f, 2.1f, 0f, true, true, 18f, 9.6f); arcTo(2.1f, 2.1f, 0f, true, true, 13.8f, 9.6f)
                moveTo(15.4f, 14.2f); curveTo(17.6f, 14.5f, 19.3f, 16f, 19.8f, 18.8f)
            }
        }
    }

    val Tabletop: ImageVector by lazy {
        lineIcon("Tabletop") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Face-to-face opposite board halves
                moveTo(4.5f, 4.5f); lineTo(19.5f, 4.5f); lineTo(19.5f, 19.5f); lineTo(4.5f, 19.5f); close()
                moveTo(4.5f, 12f); lineTo(19.5f, 12f)
                moveTo(12f, 6.8f); lineTo(12f, 9.5f)
                moveTo(10.2f, 8.2f); lineTo(12f, 6.5f); lineTo(13.8f, 8.2f)
                moveTo(12f, 17.2f); lineTo(12f, 14.5f)
                moveTo(10.2f, 15.8f); lineTo(12f, 17.5f); lineTo(13.8f, 15.8f)
            }
        }
    }

    val Puzzle: ImageVector by lazy {
        lineIcon("Puzzle") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                // Crisp four-point tactical diamond star
                moveTo(12f, 3.8f)
                lineTo(14.3f, 9.7f); lineTo(20.2f, 12f)
                lineTo(14.3f, 14.3f); lineTo(12f, 20.2f)
                lineTo(9.7f, 14.3f); lineTo(3.8f, 12f)
                lineTo(9.7f, 9.7f); close()
            }
        }
    }

    val Hint: ImageVector by lazy {
        lineIcon("Hint") {
            path(stroke = stroke, strokeLineWidth = 1.8f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(8.5f, 14.5f)
                curveTo(6.6f, 13.2f, 6f, 10.6f, 7.2f, 8.2f)
                curveTo(8.2f, 6.2f, 10f, 5f, 12f, 5f)
                curveTo(14f, 5f, 15.8f, 6.2f, 16.8f, 8.2f)
                curveTo(18f, 10.6f, 17.4f, 13.2f, 15.5f, 14.5f)
                lineTo(14.8f, 16.6f); lineTo(9.2f, 16.6f); close()
                moveTo(9.8f, 19.2f); lineTo(14.2f, 19.2f)
            }
        }
    }

    val Next: ImageVector by lazy {
        lineIcon("Next") {
            path(stroke = stroke, strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5.5f, 12f); lineTo(18.5f, 12f)
                moveTo(13.5f, 7f); lineTo(18.5f, 12f); lineTo(13.5f, 17f)
            }
        }
    }
}
