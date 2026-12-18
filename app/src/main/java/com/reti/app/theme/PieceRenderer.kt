package com.reti.app.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import com.reti.app.chess.Piece
import com.reti.app.chess.Side
import com.reti.app.theme.pieces.CharacterPieces.drawFableStorybook
import com.reti.app.theme.pieces.CharacterPieces.drawRoninImperialFiligree
import com.reti.app.theme.pieces.ClassicStauntonPieces.drawWalnutCollectorStaunton
import com.reti.app.theme.pieces.PieceColors
import com.reti.app.theme.pieces.SculptedModernPieces.drawModernSculpture
import com.reti.app.theme.pieces.SculptedModernPieces.drawWashiWoodblock

enum class FableExpression {
    NORMAL,
    CHARGING,
    DAZED,
}

/**
 * Facade for Reti's five custom vector piece families, all rendered in a normalized
 * 100×100 coordinate space so pieces remain razor-sharp at any DPI, preview size, or drag scale.
 */
object PieceRenderer {

    private fun colorsFor(set: ChessSetSpec, side: Side): PieceColors = if (side == Side.WHITE) {
        PieceColors(set.whiteFill, set.whiteShade, set.whiteStroke, set.whiteDetail, true)
    } else {
        PieceColors(set.blackFill, set.blackShade, set.blackStroke, set.blackDetail, false)
    }

    fun DrawScope.drawPiece(
        piece: Piece,
        set: ChessSetSpec,
        topLeft: Offset,
        squareSize: Float,
        alpha: Float = 1f,
        rotationDeg: Float = 0f,
        scale: Float = 1f,
        fableExpression: FableExpression = FableExpression.NORMAL,
    ) {
        val c = colorsFor(set, piece.side)
        val factor = squareSize / 100f
        val cx = topLeft.x + squareSize * 0.5f
        val cy = topLeft.y + squareSize * 0.5f

        withTransform({
            if (rotationDeg != 0f) rotate(rotationDeg, pivot = Offset(cx, cy))
            if (scale != 1f) scale(scale, scale, pivot = Offset(cx, cy))
            translate(left = topLeft.x, top = topLeft.y)
            scale(factor, factor, pivot = Offset.Zero)
        }) {
            // Grounded subtle contact shadow
            drawOval(
                color = Color.Black.copy(alpha = (if (set.isDark) 0.34f else 0.16f) * alpha),
                topLeft = Offset(20f, 83.5f),
                size = Size(60f, 8.5f),
            )

            when (set.id) {
                ChessSetId.MODERN -> drawModernSculpture(piece.type, c, alpha)
                ChessSetId.WASHI -> drawWashiWoodblock(piece.type, c, alpha)
                ChessSetId.WALNUT -> drawWalnutCollectorStaunton(piece.type, c, alpha)
                ChessSetId.RONIN -> drawRoninImperialFiligree(piece.type, c, alpha)
                ChessSetId.FABLE -> drawFableStorybook(piece.type, c, alpha, fableExpression)
            }
        }
    }
}
