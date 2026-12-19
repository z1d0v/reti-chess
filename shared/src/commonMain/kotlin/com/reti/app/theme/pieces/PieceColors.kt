package com.reti.app.theme.pieces

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke

/** Resolved color palette for a single piece side in normalized 100×100 drawing coordinates. */
internal data class PieceColors(
    val fill: Color,
    val shade: Color,
    val stroke: Color,
    val detail: Color,
    val isWhite: Boolean,
)

internal fun DrawScope.fillAndStroke(
    path: Path,
    c: PieceColors,
    alpha: Float,
    strokeWidth: Float = 2.6f,
) {
    drawPath(path, color = c.fill.copy(alpha = alpha), style = Fill)
    drawPath(
        path,
        color = c.stroke.copy(alpha = alpha),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

internal fun DrawScope.drawVolumetricBody(
    body: Path,
    rightShade: Path,
    c: PieceColors,
    alpha: Float,
    strokeWidth: Float = 2.45f,
    shadeAlpha: Float = 0.58f,
) {
    drawPath(body, color = c.fill.copy(alpha = alpha), style = Fill)
    drawPath(rightShade, color = c.shade.copy(alpha = shadeAlpha * alpha), style = Fill)
    drawPath(
        body,
        color = c.stroke.copy(alpha = alpha),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}
