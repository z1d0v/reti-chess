package com.reti.app.ui.board

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece

/**
 * Compact 2×2 live miniature board preview for Set Picker cards — inspired by
 * Chessground's StaticChessboard so users immediately see each set's exact
 * board surface and piece silhouette craft before switching.
 */
@Composable
fun MiniBoardPreview(
    chessSet: ChessSetSpec,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, chessSet.boardBorder, RoundedCornerShape(8.dp)),
    ) {
        val sq = size.width / 2f
        val squares = arrayOf(
            Triple(0, 0, true),
            Triple(1, 0, false),
            Triple(0, 1, false),
            Triple(1, 1, true),
        )
        for ((c, r, isLight) in squares) {
            drawRect(
                color = if (isLight) chessSet.lightSquare else chessSet.darkSquare,
                topLeft = Offset(c * sq, r * sq),
                size = Size(sq, sq),
            )
        }

        // Top-left: Black Queen, Top-right: Black Knight
        // Bottom-left: White Knight, Bottom-right: White King
        drawPiece(Piece(Side.BLACK, PieceType.QUEEN), chessSet, Offset(0f, 0f), sq)
        drawPiece(Piece(Side.BLACK, PieceType.KNIGHT), chessSet, Offset(sq, 0f), sq)
        drawPiece(Piece(Side.WHITE, PieceType.PAWN), chessSet, Offset(0f, sq), sq)
        drawPiece(Piece(Side.WHITE, PieceType.KING), chessSet, Offset(sq, sq), sq)
    }
}
