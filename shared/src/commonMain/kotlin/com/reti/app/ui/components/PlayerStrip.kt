package com.reti.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.chess.EngineKind
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.chess.GameMode
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.theme.RetiType
import com.reti.app.ui.GameUiState

/** Player nameplate, captured material silhouettes, lead score, and tabular OTB clock. */
@Composable
fun PlayerStrip(
    side: Side,
    label: String,
    isActiveTurn: Boolean,
    isThinking: Boolean,
    captured: List<PieceType>,
    leadPoints: Int,
    clockMs: Long?,
    showMetadata: Boolean,
    rotate180: Boolean,
    set: ChessSetSpec,
) {
    val type = RetiType.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { if (rotate180) rotationZ = 180f }
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (showMetadata) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isActiveTurn) set.accent else set.mutedDim.copy(alpha = 0.35f)),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = label,
                        style = type.rowTitle.copy(color = if (isActiveTurn) set.ink else set.muted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (isThinking) {
                        Spacer(Modifier.width(8.dp))
                        Text(text = "thinking…", style = type.monoAccent)
                    }
                }

                if (captured.isNotEmpty() || leadPoints > 0) {
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                    ) {
                        Spacer(Modifier.width(14.dp))
                        val capturedSide = side.opposite()
                        for (pt in captured.take(12)) {
                            Canvas(modifier = Modifier.size(14.dp)) {
                                drawPiece(
                                    piece = Piece(capturedSide, pt),
                                    set = set,
                                    topLeft = Offset.Zero,
                                    squareSize = size.width,
                                    alpha = 0.85f,
                                )
                            }
                        }
                        if (leadPoints > 0) {
                            Spacer(Modifier.width(5.dp))
                            Text(text = "+$leadPoints", style = type.monoAccent)
                        }
                    }
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        if (clockMs != null) {
            val isLow = clockMs in 1L..10_000L
            val clockBg = when {
                isLow && isActiveTurn -> set.dangerWash
                isActiveTurn -> set.accentWash
                else -> set.surfaceElev
            }
            val clockBorder = when {
                isLow && isActiveTurn -> set.danger
                isActiveTurn -> set.accentHairline
                else -> set.hairline
            }
            val clockInk = when {
                isLow -> set.danger
                isActiveTurn -> set.ink
                else -> set.muted
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(clockBg)
                    .border(1.dp, clockBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatClock(clockMs),
                    style = type.clock.copy(color = clockInk),
                )
            }
        }
    }
}

fun resolvePlayerLabel(ui: GameUiState, side: Side): String {
    if (ui.isPuzzleMode && ui.activePuzzle != null) {
        return if (side == ui.activePuzzle.playerSide) {
            "You · ${ui.activePuzzle.title}"
        } else {
            if (side == Side.WHITE) "White" else "Black"
        }
    }
    val rungElo = ui.activeAscentRungElo
    if (rungElo != null) {
        if (side == ui.humanSide) {
            return "You"
        }
        val engineName = if (ui.settings.engineKind == EngineKind.KOTLIN) "Reti" else "Maia-3"
        return "$engineName · $rungElo"
    }
    return when (ui.mode) {
        GameMode.VS_COMPUTER -> {
            if (side == ui.humanSide) {
                "You"
            } else {
                val engineName = if (ui.studyLabel != null || ui.settings.engineKind == EngineKind.KOTLIN) {
                    "Reti"
                } else {
                    "Maia-3"
                }
                "$engineName · ${ui.difficulty.label}"
            }
        }
        GameMode.PASS_AND_PLAY, GameMode.TABLETOP -> {
            if (side == Side.WHITE) "White" else "Black"
        }
    }
}

internal fun formatClock(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    if (clamped < 20_000L) {
        val secs = (clamped / 1000L).toString().padStart(2, '0')
        val tenths = (clamped % 1000L) / 100L
        return "0:$secs.$tenths"
    }
    val totalSecs = (clamped + 999L) / 1000L
    val mins = totalSecs / 60L
    val secs = (totalSecs % 60L).toString().padStart(2, '0')
    return "$mins:$secs"
}
