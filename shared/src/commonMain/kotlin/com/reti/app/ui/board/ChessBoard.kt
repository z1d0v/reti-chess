package com.reti.app.ui.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.reti.app.chess.BoardState
import com.reti.app.chess.ChessMove
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.Side
import com.reti.app.chess.Squares
import com.reti.app.theme.CaptureAnimationStyle
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.ChessSetSpec
import com.reti.app.theme.PieceRenderer.drawPiece
import com.reti.app.theme.RetiType
import com.reti.app.ui.MoveAnimEvent
import com.reti.app.ui.PendingPromotion
import com.reti.app.ui.board.FableFightOverlay.drawFableFight
import com.reti.app.ui.board.ModernSignatureOverlay.drawModernCapture
import com.reti.app.ui.board.ModernSignatureOverlay.drawModernSignatureGlide
import com.reti.app.ui.board.RoninDuelOverlay.drawRoninDuel
import com.reti.app.ui.board.WalnutSignatureOverlay.drawWalnutCapture
import com.reti.app.ui.board.WalnutSignatureOverlay.drawWalnutSignatureGlide
import com.reti.app.ui.board.WashiZenOverlay.drawWashiSlowGlide
import com.reti.app.ui.board.WashiZenOverlay.drawWashiZenCapture
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.time.TimeSource

private data class ActiveDrag(
    val fromSquare: Int,
    val piece: Piece,
    val pointerPos: Offset,
)

/**
 * Six-layer high-FPS Compose chessboard:
 * 1. Static board squares + subtle surface finish + corner-tucked coordinates
 * 2. Square highlights (last move, selection, check radial glow, drag target ring)
 * 3. Resting pieces (with 180° Tabletop flip for Black)
 * 4. Animated move glide / castling rook glide / capture fade / Fable Kids capture fight!
 * 5. Legal move dots & capture rings
 * 6. Isolated floating dragged piece (lambda graphicsLayer, thumb lift-offset, zero root recomposition)
 *    + Inline promotion popover anchored over the promotion square.
 */
@Composable
fun ChessBoard(
    state: BoardState,
    chessSet: ChessSetSpec,
    orientation: Side,
    tabletopMode: Boolean,
    selectedSquare: Int,
    legalMovesFromSelected: List<ChessMove>,
    lastMove: ChessMove?,
    checkedKingSquare: Int,
    hintSquare: Int = Squares.NONE,
    hintArrow: Pair<Int, Int>? = null,
    showCoordinates: Boolean,
    showLegalHints: Boolean,
    tableAnimations: Boolean = true,
    pendingPromotion: PendingPromotion?,
    moveAnim: MoveAnimEvent?,
    interactive: Boolean,
    onSquareTap: (Int) -> Unit,
    onPiecePickup: (Int) -> Unit,
    onMoveAttempt: (from: Int, to: Int) -> Unit,
    onPromotionSelect: (PieceType) -> Unit,
    onPromotionDismiss: () -> Unit,
    onKingLongPress: (() -> Unit)? = null,
    onSkipCaptureAnimation: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val coordFontFamily = RetiType.current.mono.fontFamily ?: FontFamily.Monospace

    // Keep fresh references for pointerInput without restarting gesture detector on every board update
    val currentState by rememberUpdatedState(state)
    val currentOrientation by rememberUpdatedState(orientation)
    val currentTabletop by rememberUpdatedState(tabletopMode)
    val currentInteractive by rememberUpdatedState(interactive)
    val currentPendingPromo by rememberUpdatedState(pendingPromotion)
    val currentOnTap by rememberUpdatedState(onSquareTap)
    val currentOnPickup by rememberUpdatedState(onPiecePickup)
    val currentOnMove by rememberUpdatedState(onMoveAttempt)
    val currentOnKingLongPress by rememberUpdatedState(onKingLongPress)
    val currentOnSkipCapture by rememberUpdatedState(onSkipCaptureAnimation)
    val animScope = rememberCoroutineScope()

    var activeDrag by remember { mutableStateOf<ActiveDrag?>(null) }
    var kingHoldSquare by remember { mutableStateOf(Squares.NONE) }
    val kingHoldProgress = remember { Animatable(0f) }

    LaunchedEffect(kingHoldSquare) {
        if (kingHoldSquare != Squares.NONE) {
            kingHoldProgress.snapTo(0f)
            delay(150L)
            kingHoldProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 400, easing = LinearEasing),
            )
        } else {
            kingHoldProgress.snapTo(0f)
        }
    }

    // Drive per-table 60–120 FPS signature glides & capture choreographies (or crisp 115 ms calm glide when off)
    val animProgress = remember { Animatable(1f) }
    val captureStyle = if (tableAnimations && moveAnim != null && moveAnim.capturedPiece != null) {
        chessSet.id.captureStyle
    } else {
        CaptureAnimationStyle.CALM_FADE
    }
    val hasCustomCapture = captureStyle != CaptureAnimationStyle.CALM_FADE
    val currentMoveAnim by rememberUpdatedState(moveAnim)
    val currentHasCustomCapture by rememberUpdatedState(hasCustomCapture)
    val hasCustomGlide = tableAnimations && (
        chessSet.id == ChessSetId.MODERN ||
            chessSet.id == ChessSetId.WASHI ||
            chessSet.id == ChessSetId.WALNUT
        )
    val hasSpectatorFight = captureStyle == CaptureAnimationStyle.RONIN_DUEL ||
        captureStyle == CaptureAnimationStyle.FABLE_SCUFFLE

    LaunchedEffect(moveAnim?.id) {
        if (moveAnim != null && (moveAnim.animateGlide || hasCustomCapture)) {
            animProgress.snapTo(0f)
            val duration = when (captureStyle) {
                CaptureAnimationStyle.MODERN_ARCHITECTURAL -> 640
                CaptureAnimationStyle.WASHI_ZEN -> 1320
                CaptureAnimationStyle.WALNUT_HEIRLOOM -> 860
                CaptureAnimationStyle.FABLE_SCUFFLE -> 680
                CaptureAnimationStyle.RONIN_DUEL -> 1850
                CaptureAnimationStyle.CALM_FADE -> if (tableAnimations) chessSet.slideDurationMs else 115
            }
            val easing = if (hasCustomCapture || hasCustomGlide) {
                LinearEasing
            } else {
                FastOutSlowInEasing
            }
            animProgress.animateTo(1f, animationSpec = tween(durationMillis = duration, easing = easing))
        } else {
            animProgress.snapTo(1f)
        }
    }

    // Cancel any leftover drag or hold if turn changes or board becomes non-interactive
    LaunchedEffect(state.turn, interactive, pendingPromotion) {
        if (!interactive || pendingPromotion != null) {
            activeDrag = null
            kingHoldSquare = Squares.NONE
        }
    }

    val legalDestSet = remember(legalMovesFromSelected) {
        legalMovesFromSelected.mapTo(HashSet(legalMovesFromSelected.size)) { it.to }
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .border(1.dp, chessSet.boardBorder),
    ) {
        val boardPx = with(density) { maxWidth.toPx() }
        val squarePx = boardPx / 8f
        val dragSlopPx = with(density) { 8.dp.toPx() }

        fun squareToTopLeft(sq: Int): Offset {
            val file = Squares.fileOf(sq)
            val rank = Squares.rankOf(sq)
            val col = if (orientation == Side.WHITE) file else 7 - file
            val row = if (orientation == Side.WHITE) 7 - rank else rank
            return Offset(col * squarePx, row * squarePx)
        }

        fun pointToSquare(pos: Offset, orient: Side): Int {
            val col = floor(pos.x / squarePx).toInt().coerceIn(0, 7)
            val row = floor(pos.y / squarePx).toInt().coerceIn(0, 7)
            val file = if (orient == Side.WHITE) col else 7 - col
            val rank = if (orient == Side.WHITE) 7 - row else row
            return Squares.of(file, rank)
        }

        fun liftedPos(pointer: Offset, pieceSide: Side, tabletop: Boolean): Offset {
            // Lift piece away from the player's thumb (downward for opposite player in Tabletop mode!)
            val liftDir = if (tabletop && pieceSide == Side.BLACK) 1f else -1f
            return Offset(pointer.x, pointer.y + liftDir * squarePx * 0.85f)
        }

        fun pieceRotation(side: Side): Float = if (tabletopMode && side == Side.BLACK) 180f else 0f

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(boardPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Tap anywhere on the board while a custom capture/fight animation is running
                        // to finish it immediately and wake any pending engine or end-of-game pacing wait.
                        if (currentPendingPromo == null &&
                            currentMoveAnim != null &&
                            currentHasCustomCapture &&
                            animProgress.value < 0.999f
                        ) {
                            down.consume()
                            animScope.launch { animProgress.snapTo(1f) }
                            currentOnSkipCapture()
                            while (true) {
                                val drain = awaitPointerEvent()
                                val ch = drain.changes.firstOrNull { it.id == down.id }
                                ch?.consume()
                                if (ch == null || !ch.pressed) break
                            }
                            return@awaitEachGesture
                        }
                        if (!currentInteractive || currentPendingPromo != null) return@awaitEachGesture

                        val downPos = down.position
                        val downSq = pointToSquare(downPos, currentOrientation)
                        val downPiece = currentState.pieceAt(downSq)
                        val canDrag = downPiece != null && downPiece.side == currentState.turn
                        val canLongPressKing = canDrag &&
                            downPiece?.type == PieceType.KING &&
                            currentOnKingLongPress != null

                        var dragging = false
                        var lastPointer = downPos
                        val pressStartMark = TimeSource.Monotonic.markNow()
                        if (canLongPressKing) {
                            kingHoldSquare = downSq
                        }

                        try {
                            while (true) {
                                val event = if (canLongPressKing && !dragging) {
                                    val remaining = 550L - pressStartMark.elapsedNow().inWholeMilliseconds
                                    if (remaining <= 0L) null else withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                } else {
                                    awaitPointerEvent()
                                }

                                if (event == null) {
                                    // Finger held stationary on active-turn King for 550 ms -> resign prompt
                                    kingHoldSquare = Squares.NONE
                                    activeDrag = null
                                    currentOnKingLongPress?.invoke()
                                    while (true) {
                                        val drain = awaitPointerEvent()
                                        val ch = drain.changes.firstOrNull { it.id == down.id }
                                        ch?.consume()
                                        if (ch == null || !ch.pressed) break
                                    }
                                    break
                                }

                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    kingHoldSquare = Squares.NONE
                                    // Finger lifted!
                                    if (dragging && canDrag) {
                                        val dropCenter = liftedPos(lastPointer, downPiece!!.side, currentTabletop)
                                        val inBounds = dropCenter.x in -squarePx * 0.35f..(boardPx + squarePx * 0.35f) &&
                                            dropCenter.y in -squarePx * 0.35f..(boardPx + squarePx * 0.35f)
                                        activeDrag = null
                                        if (inBounds) {
                                            val targetSq = pointToSquare(dropCenter, currentOrientation)
                                            if (targetSq != downSq) {
                                                currentOnMove(downSq, targetSq)
                                            }
                                        }
                                    } else {
                                        activeDrag = null
                                        currentOnTap(downSq)
                                    }
                                    break
                                }
                                lastPointer = change.position
                                if (canDrag) {
                                    if (!dragging && hypot(
                                            (lastPointer.x - downPos.x).toDouble(),
                                            (lastPointer.y - downPos.y).toDouble(),
                                        ) >= dragSlopPx
                                    ) {
                                        dragging = true
                                        kingHoldSquare = Squares.NONE
                                        currentOnPickup(downSq)
                                    }
                                    if (dragging) {
                                        change.consume()
                                        activeDrag = ActiveDrag(downSq, downPiece!!, lastPointer)
                                    }
                                }
                            }
                        } finally {
                            kingHoldSquare = Squares.NONE
                        }
                    }
                },
        ) {
            // LAYER 1 & 2: Static 8x8 board, subtle surface finish, corner coordinates, highlights
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawBoardGridAndCoordinates(
                    set = chessSet,
                    orientation = orientation,
                    squarePx = squarePx,
                    showCoordinates = showCoordinates,
                    textMeasurer = textMeasurer,
                    coordFontFamily = coordFontFamily,
                )

                // Last-move highlight
                if (lastMove != null) {
                    for (sq in intArrayOf(lastMove.from, lastMove.to)) {
                        val isLight = ((Squares.fileOf(sq) + Squares.rankOf(sq)) and 1) == 1
                        drawRect(
                            color = if (isLight) chessSet.lastMoveLight else chessSet.lastMoveDark,
                            topLeft = squareToTopLeft(sq),
                            size = Size(squarePx, squarePx),
                        )
                    }
                }

                // Selected square highlight
                if (selectedSquare != Squares.NONE) {
                    drawRect(
                        color = chessSet.selectedSquare,
                        topLeft = squareToTopLeft(selectedSquare),
                        size = Size(squarePx, squarePx),
                    )
                }

                // Check radial crimson/danger halo on threatened king
                if (checkedKingSquare != Squares.NONE) {
                    val tl = squareToTopLeft(checkedKingSquare)
                    val center = Offset(tl.x + squarePx * 0.5f, tl.y + squarePx * 0.5f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                chessSet.checkHalo,
                                chessSet.checkHalo.copy(alpha = 0.45f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = squarePx * 0.58f,
                        ),
                        radius = squarePx * 0.58f,
                        center = center,
                    )
                }

                // Drag drop-target halo ring
                activeDrag?.let { drag ->
                    val dropPos = liftedPos(drag.pointerPos, drag.piece.side, tabletopMode)
                    val targetSq = pointToSquare(dropPos, orientation)
                    val tl = squareToTopLeft(targetSq)
                    val isLegalTarget = targetSq in legalDestSet
                    drawRect(
                        color = if (isLegalTarget) chessSet.accent.copy(alpha = 0.30f) else chessSet.ink.copy(alpha = 0.12f),
                        topLeft = tl,
                        size = Size(squarePx, squarePx),
                    )
                    drawRect(
                        color = if (isLegalTarget) chessSet.accent else chessSet.ink.copy(alpha = 0.35f),
                        topLeft = Offset(tl.x + 1.5f, tl.y + 1.5f),
                        size = Size(squarePx - 3f, squarePx - 3f),
                        style = Stroke(width = 3f),
                    )
                }

                // LAYER 3: Resting pieces (skip dragged piece & currently-animating target/castle-rook squares)
                val animRunning = moveAnim != null && animProgress.value < 0.999f
                val hiddenDestSq = if (animRunning) moveAnim!!.move.to else Squares.NONE
                val hiddenCastleRookSq = if (animRunning && moveAnim!!.move.isCastle) {
                    castleRookToSquare(moveAnim.move, moveAnim.movedPiece.side)
                } else {
                    Squares.NONE
                }
                val draggedFromSq = activeDrag?.fromSquare ?: Squares.NONE

                // Cinematic spectator reactions: during Ronin & Fable fights, nearby pieces physically
                // step back to clear the arena, lean inward to watch, and flinch on the Impact Frame.
                // On Washi Zen captures, neighboring pieces remain in reverent stillness.
                val spectatorEnv = if (animRunning && hasSpectatorFight) {
                    val p = animProgress.value
                    when (captureStyle) {
                        CaptureAnimationStyle.RONIN_DUEL -> when {
                            p < 0.16f -> (p / 0.16f).let { u -> u * u * (3f - 2f * u) }
                            p > 0.84f -> ((1f - p) / 0.16f).let { u -> u * u * (3f - 2f * u) }
                            else -> 1f
                        }
                        CaptureAnimationStyle.FABLE_SCUFFLE -> kotlin.math.sin(p * kotlin.math.PI).toFloat()
                        else -> 0f
                    }
                } else {
                    0f
                }
                val impactFlinch = if (animRunning && captureStyle == CaptureAnimationStyle.RONIN_DUEL) {
                    val p = animProgress.value
                    if (p in 0.585f..0.72f) kotlin.math.sin(((p - 0.585f) / 0.135f) * kotlin.math.PI).toFloat() else 0f
                } else if (animRunning && captureStyle == CaptureAnimationStyle.FABLE_SCUFFLE) {
                    val p = animProgress.value
                    if (p in 0.42f..0.64f) kotlin.math.sin(((p - 0.42f) / 0.22f) * kotlin.math.PI).toFloat() else 0f
                } else {
                    0f
                }
                val fightToSq = if (animRunning && hasSpectatorFight) moveAnim!!.move.to else Squares.NONE
                val fightToCenter = if (fightToSq != Squares.NONE) {
                    val tl = squareToTopLeft(fightToSq)
                    Offset(tl.x + squarePx * 0.5f, tl.y + squarePx * 0.5f)
                } else {
                    Offset.Zero
                }

                for (sq in 0..63) {
                    if (sq == draggedFromSq || sq == hiddenDestSq || sq == hiddenCastleRookSq) continue
                    val piece = state.pieceAt(sq) ?: continue
                    val baseTl = squareToTopLeft(sq)
                    var drawTl = baseTl
                    var extraRot = 0f

                    if (spectatorEnv > 0.01f && fightToSq != Squares.NONE) {
                        val df = kotlin.math.abs(Squares.fileOf(sq) - Squares.fileOf(fightToSq))
                        val dr = kotlin.math.abs(Squares.rankOf(sq) - Squares.rankOf(fightToSq))
                        val cheb = maxOf(df, dr)
                        val myC = Offset(baseTl.x + squarePx * 0.5f, baseTl.y + squarePx * 0.5f)
                        val vx = myC.x - fightToCenter.x
                        val vy = myC.y - fightToCenter.y
                        val distPx = hypot(vx.toDouble(), vy.toDouble()).toFloat().coerceAtLeast(1f)
                        val ux = vx / distPx
                        val uy = vy / distPx
                        val isRonin = captureStyle == CaptureAnimationStyle.RONIN_DUEL

                        val pushFrac = when {
                            cheb == 1 -> if (isRonin) 0.26f else 0.16f
                            cheb == 2 -> if (isRonin) 0.14f else 0.07f
                            isRonin -> 0.045f // Outer ranks also step subtly on full-board Ronin manga duel!
                            else -> 0f
                        }
                        if (pushFrac > 0f) {
                            val stepDist = squarePx * (pushFrac * spectatorEnv + 0.075f * impactFlinch * (if (cheb <= 2) 1f else 0.6f))
                            val hopY = -squarePx * 0.085f * impactFlinch * (if (cheb <= 2) 1f else 0.55f)
                            drawTl = Offset(baseTl.x + ux * stepDist, baseTl.y + uy * stepDist + hopY)
                            // Lean/tilt subtly inward facing the fight to watch!
                            val towardX = if (vx > 1f) -1f else if (vx < -1f) 1f else 0f
                            val maxTilt = if (cheb <= 2) 10f else 5.5f
                            extraRot = towardX * maxTilt * spectatorEnv - towardX * 4.5f * impactFlinch
                        }
                    }

                    drawPiece(
                        piece = piece,
                        set = chessSet,
                        topLeft = drawTl,
                        squareSize = squarePx,
                        rotationDeg = pieceRotation(piece.side) + extraRot,
                    )
                }

                // LAYER 4: Active move glide / capture fade / castling rook / Fable scuffle / Ronin duel!
                if (animRunning) {
                    val activeAnim = moveAnim!!
                    val p = animProgress.value
                    val m = activeAnim.move
                    val fromTl = squareToTopLeft(m.from)
                    val toTl = squareToTopLeft(m.to)

                    when (captureStyle) {
                        CaptureAnimationStyle.MODERN_ARCHITECTURAL -> {
                            val captured = activeAnim.capturedPiece!!
                            val capSq = if (m.isEnPassant) {
                                Squares.of(Squares.fileOf(m.to), Squares.rankOf(m.from))
                            } else {
                                m.to
                            }
                            val displayAttacker = if (m.promotion != null) {
                                Piece(activeAnim.movedPiece.side, m.promotion)
                            } else {
                                activeAnim.movedPiece
                            }
                            drawModernCapture(
                                progress = p,
                                fromTopLeft = fromTl,
                                toTopLeft = toTl,
                                captureSquareTopLeft = squareToTopLeft(capSq),
                                attacker = displayAttacker,
                                defender = captured,
                                set = chessSet,
                                squareSize = squarePx,
                                attackerRotationBase = pieceRotation(displayAttacker.side),
                                defenderRotationBase = pieceRotation(captured.side),
                            )
                        }

                        CaptureAnimationStyle.WASHI_ZEN -> {
                            val captured = activeAnim.capturedPiece!!
                            val capSq = if (m.isEnPassant) {
                                Squares.of(Squares.fileOf(m.to), Squares.rankOf(m.from))
                            } else {
                                m.to
                            }
                            val displayAttacker = if (m.promotion != null) {
                                Piece(activeAnim.movedPiece.side, m.promotion)
                            } else {
                                activeAnim.movedPiece
                            }
                            drawWashiZenCapture(
                                progress = p,
                                fromTopLeft = fromTl,
                                toTopLeft = toTl,
                                captureSquareTopLeft = squareToTopLeft(capSq),
                                attacker = displayAttacker,
                                defender = captured,
                                set = chessSet,
                                squareSize = squarePx,
                                attackerRotationBase = pieceRotation(displayAttacker.side),
                                defenderRotationBase = pieceRotation(captured.side),
                            )
                        }

                        CaptureAnimationStyle.WALNUT_HEIRLOOM -> {
                            val captured = activeAnim.capturedPiece!!
                            val capSq = if (m.isEnPassant) {
                                Squares.of(Squares.fileOf(m.to), Squares.rankOf(m.from))
                            } else {
                                m.to
                            }
                            val displayAttacker = if (m.promotion != null) {
                                Piece(activeAnim.movedPiece.side, m.promotion)
                            } else {
                                activeAnim.movedPiece
                            }
                            drawWalnutCapture(
                                progress = p,
                                fromTopLeft = fromTl,
                                toTopLeft = toTl,
                                captureSquareTopLeft = squareToTopLeft(capSq),
                                attacker = displayAttacker,
                                defender = captured,
                                set = chessSet,
                                squareSize = squarePx,
                                attackerRotationBase = pieceRotation(displayAttacker.side),
                                defenderRotationBase = pieceRotation(captured.side),
                            )
                        }

                        CaptureAnimationStyle.FABLE_SCUFFLE -> {
                            val captured = activeAnim.capturedPiece!!
                            drawFableFight(
                                progress = p,
                                fromTopLeft = fromTl,
                                toTopLeft = toTl,
                                attacker = activeAnim.movedPiece,
                                defender = captured,
                                set = chessSet,
                                squareSize = squarePx,
                                attackerRotationBase = pieceRotation(activeAnim.movedPiece.side),
                                defenderRotationBase = pieceRotation(captured.side),
                            )
                        }

                        CaptureAnimationStyle.RONIN_DUEL -> {
                            val captured = activeAnim.capturedPiece!!
                            drawRoninDuel(
                                progress = p,
                                fromTopLeft = fromTl,
                                toTopLeft = toTl,
                                attacker = activeAnim.movedPiece,
                                defender = captured,
                                set = chessSet,
                                squareSize = squarePx,
                                attackerRotationBase = pieceRotation(activeAnim.movedPiece.side),
                                defenderRotationBase = pieceRotation(captured.side),
                                textMeasurer = textMeasurer,
                            )
                        }

                        CaptureAnimationStyle.CALM_FADE -> {
                            // Gentle capture fade-out on destination (or en passant square)
                            activeAnim.capturedPiece?.let { cap ->
                                val capSq = if (m.isEnPassant) {
                                    Squares.of(Squares.fileOf(m.to), Squares.rankOf(m.from))
                                } else {
                                    m.to
                                }
                                val fade = (1f - p * 1.4f).coerceIn(0f, 1f)
                                if (fade > 0.02f) {
                                    drawPiece(
                                        piece = cap,
                                        set = chessSet,
                                        topLeft = squareToTopLeft(capSq),
                                        squareSize = squarePx,
                                        alpha = fade,
                                        rotationDeg = pieceRotation(cap.side),
                                        scale = 1f - 0.12f * (1f - fade),
                                    )
                                }
                            }

                            val displayPiece = if (m.promotion != null) {
                                Piece(activeAnim.movedPiece.side, m.promotion)
                            } else {
                                activeAnim.movedPiece
                            }

                            when (if (tableAnimations) chessSet.id else null) {
                                ChessSetId.MODERN -> {
                                    if (m.isCastle) {
                                        val rFrom = castleRookFromSquare(m, activeAnim.movedPiece.side)
                                        val rTo = castleRookToSquare(m, activeAnim.movedPiece.side)
                                        drawModernSignatureGlide(
                                            progress = p,
                                            fromTopLeft = squareToTopLeft(rFrom),
                                            toTopLeft = squareToTopLeft(rTo),
                                            piece = Piece(activeAnim.movedPiece.side, PieceType.ROOK),
                                            set = chessSet,
                                            squareSize = squarePx,
                                            rotationDeg = pieceRotation(activeAnim.movedPiece.side),
                                        )
                                    }
                                    drawModernSignatureGlide(
                                        progress = p,
                                        fromTopLeft = fromTl,
                                        toTopLeft = toTl,
                                        piece = displayPiece,
                                        set = chessSet,
                                        squareSize = squarePx,
                                        rotationDeg = pieceRotation(displayPiece.side),
                                    )
                                }

                                ChessSetId.WASHI -> {
                                    if (m.isCastle) {
                                        val rFrom = castleRookFromSquare(m, activeAnim.movedPiece.side)
                                        val rTo = castleRookToSquare(m, activeAnim.movedPiece.side)
                                        drawWashiSlowGlide(
                                            progress = p,
                                            fromTopLeft = squareToTopLeft(rFrom),
                                            toTopLeft = squareToTopLeft(rTo),
                                            piece = Piece(activeAnim.movedPiece.side, PieceType.ROOK),
                                            set = chessSet,
                                            squareSize = squarePx,
                                            rotationDeg = pieceRotation(activeAnim.movedPiece.side),
                                        )
                                    }
                                    drawWashiSlowGlide(
                                        progress = p,
                                        fromTopLeft = fromTl,
                                        toTopLeft = toTl,
                                        piece = displayPiece,
                                        set = chessSet,
                                        squareSize = squarePx,
                                        rotationDeg = pieceRotation(displayPiece.side),
                                    )
                                }

                                ChessSetId.WALNUT -> {
                                    if (m.isCastle) {
                                        val rFrom = castleRookFromSquare(m, activeAnim.movedPiece.side)
                                        val rTo = castleRookToSquare(m, activeAnim.movedPiece.side)
                                        drawWalnutSignatureGlide(
                                            progress = p,
                                            fromTopLeft = squareToTopLeft(rFrom),
                                            toTopLeft = squareToTopLeft(rTo),
                                            piece = Piece(activeAnim.movedPiece.side, PieceType.ROOK),
                                            set = chessSet,
                                            squareSize = squarePx,
                                            rotationDeg = pieceRotation(activeAnim.movedPiece.side),
                                        )
                                    }
                                    drawWalnutSignatureGlide(
                                        progress = p,
                                        fromTopLeft = fromTl,
                                        toTopLeft = toTl,
                                        piece = displayPiece,
                                        set = chessSet,
                                        squareSize = squarePx,
                                        rotationDeg = pieceRotation(displayPiece.side),
                                    )
                                }

                                else -> {
                                    if (m.isCastle) {
                                        val rFrom = castleRookFromSquare(m, activeAnim.movedPiece.side)
                                        val rTo = castleRookToSquare(m, activeAnim.movedPiece.side)
                                        val rFromTl = squareToTopLeft(rFrom)
                                        val rToTl = squareToTopLeft(rTo)
                                        drawPiece(
                                            piece = Piece(activeAnim.movedPiece.side, PieceType.ROOK),
                                            set = chessSet,
                                            topLeft = Offset(
                                                rFromTl.x + (rToTl.x - rFromTl.x) * p,
                                                rFromTl.y + (rToTl.y - rFromTl.y) * p,
                                            ),
                                            squareSize = squarePx,
                                            rotationDeg = pieceRotation(activeAnim.movedPiece.side),
                                        )
                                    }
                                    drawPiece(
                                        piece = displayPiece,
                                        set = chessSet,
                                        topLeft = Offset(
                                            fromTl.x + (toTl.x - fromTl.x) * p,
                                            fromTl.y + (toTl.y - fromTl.y) * p,
                                        ),
                                        squareSize = squarePx,
                                        rotationDeg = pieceRotation(displayPiece.side),
                                    )
                                }
                            }
                        }
                    }
                }

                // LAYER 5: Quiet legal-move dots on empty destination squares (no loud red capture rings!)
                if (showLegalHints && legalMovesFromSelected.isNotEmpty()) {
                    val drawn = HashSet<Int>(legalMovesFromSelected.size)
                    for (m in legalMovesFromSelected) {
                        if (m.isCapture || !drawn.add(m.to)) continue
                        val tl = squareToTopLeft(m.to)
                        val center = Offset(tl.x + squarePx * 0.5f, tl.y + squarePx * 0.5f)
                        drawCircle(
                            color = chessSet.legalDot,
                            radius = squarePx * 0.145f,
                            center = center,
                        )
                    }
                }

                // Subtle circular hold-ring while pressing own King stationary (~150–550 ms) to resign
                if (kingHoldSquare != Squares.NONE) {
                    val hp = kingHoldProgress.value
                    if (hp > 0.01f) {
                        val tl = squareToTopLeft(kingHoldSquare)
                        val inset = squarePx * 0.09f
                        val arcSize = Size(squarePx - inset * 2f, squarePx - inset * 2f)
                        val arcTopLeft = Offset(tl.x + inset, tl.y + inset)
                        val strokePx = 2.6.dp.toPx()
                        drawArc(
                            color = chessSet.danger.copy(alpha = 0.22f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx),
                        )
                        drawArc(
                            color = chessSet.danger.copy(alpha = 0.88f),
                            startAngle = -90f,
                            sweepAngle = 360f * hp,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                }
            }

            // LAYER 5b: Isolated living Hint overlay (architectural focus reticle + curved/comet trajectory)
            if ((hintSquare != Squares.NONE || hintArrow != null) &&
                !(moveAnim != null && animProgress.value < 0.999f)
            ) {
                BoardHintOverlay(
                    state = state,
                    chessSet = chessSet,
                    orientation = orientation,
                    squarePx = squarePx,
                    hintSquare = hintSquare,
                    hintArrow = hintArrow,
                )
            }

            // LAYER 6: Isolated floating dragged piece (120 FPS draw-phase translation, lifted above thumb!)
            activeDrag?.let { drag ->
                val liftCenter = liftedPos(drag.pointerPos, drag.piece.side, tabletopMode)
                val floatingSizeDp = with(density) { (squarePx * 1.18f).toDp() }
                Canvas(
                    modifier = Modifier
                        .size(floatingSizeDp)
                        .graphicsLayer {
                            translationX = liftCenter.x - (squarePx * 1.18f) * 0.5f
                            translationY = liftCenter.y - (squarePx * 1.18f) * 0.5f
                        },
                ) {
                    drawPiece(
                        piece = drag.piece,
                        set = chessSet,
                        topLeft = Offset.Zero,
                        squareSize = size.width,
                        rotationDeg = pieceRotation(drag.piece.side),
                    )
                }
            }

            // INLINE PROMOTION PICKER anchored directly on the promotion file
            if (pendingPromotion != null) {
                PromotionOverlay(
                    pending = pendingPromotion,
                    chessSet = chessSet,
                    orientation = orientation,
                    tabletopMode = tabletopMode,
                    squarePx = squarePx,
                    onSelect = onPromotionSelect,
                    onDismiss = onPromotionDismiss,
                )
            }
        }
    }
}

@Composable
private fun PromotionOverlay(
    pending: PendingPromotion,
    chessSet: ChessSetSpec,
    orientation: Side,
    tabletopMode: Boolean,
    squarePx: Float,
    onSelect: (PieceType) -> Unit,
    onDismiss: () -> Unit,
) {
    val density = LocalDensity.current
    val squareDp = with(density) { squarePx.toDp() }
    val file = Squares.fileOf(pending.to)
    val rank = Squares.rankOf(pending.to)
    val col = if (orientation == Side.WHITE) file else 7 - file
    val isTopEdge = if (orientation == Side.WHITE) rank == 7 else rank == 0
    val topRow = if (isTopEdge) 0 else 4
    val pieces = if (isTopEdge) PieceType.PROMOTIONS else PieceType.PROMOTIONS.reversed()
    val rot = if (tabletopMode && pending.side == Side.BLACK) 180f else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(chessSet.scrim.copy(alpha = 0.52f))
            .clickable(onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier
                .offset { IntOffset((col * squarePx).roundToInt(), (topRow * squarePx).roundToInt()) }
                .shadow(10.dp, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(chessSet.surfaceElev)
                .border(1.dp, chessSet.accentHairline, RoundedCornerShape(8.dp)),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            for (type in pieces) {
                Box(
                    modifier = Modifier
                        .size(squareDp)
                        .clickable { onSelect(type) },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPiece(
                            piece = Piece(pending.side, type),
                            set = chessSet,
                            topLeft = Offset.Zero,
                            squareSize = size.width,
                            rotationDeg = rot,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawBoardGridAndCoordinates(
    set: ChessSetSpec,
    orientation: Side,
    squarePx: Float,
    showCoordinates: Boolean,
    textMeasurer: TextMeasurer,
    coordFontFamily: FontFamily,
) {
    for (row in 0..7) {
        for (col in 0..7) {
            val file = if (orientation == Side.WHITE) col else 7 - col
            val rank = if (orientation == Side.WHITE) 7 - row else row
            val isLight = ((file + rank) and 1) == 1
            val sqColor = if (isLight) set.lightSquare else set.darkSquare
            val tl = Offset(col * squarePx, row * squarePx)
            drawRect(color = sqColor, topLeft = tl, size = Size(squarePx, squarePx))

            // Subtle signature surface craft per set (restrained, zero visual clutter)
            if (set.id == ChessSetId.WASHI && !isLight) {
                // Faint horizontal washi fiber lines on dark paper squares
                val fiber = set.ink.copy(alpha = 0.032f)
                drawLine(fiber, Offset(tl.x + 4f, tl.y + squarePx * 0.34f), Offset(tl.x + squarePx - 4f, tl.y + squarePx * 0.34f), 1f)
                drawLine(fiber, Offset(tl.x + 6f, tl.y + squarePx * 0.72f), Offset(tl.x + squarePx - 6f, tl.y + squarePx * 0.72f), 1f)
            } else if (set.id == ChessSetId.WALNUT) {
                // Smooth satin horizontal wood-grain sheen across maple & roasted walnut squares
                val grain = (if (isLight) Color(0xFF8C5B32) else Color(0xFF422410)).copy(alpha = if (isLight) 0.055f else 0.10f)
                drawLine(grain, Offset(tl.x, tl.y + squarePx * 0.22f), Offset(tl.x + squarePx, tl.y + squarePx * 0.25f), 1.4f)
                drawLine(grain, Offset(tl.x, tl.y + squarePx * 0.54f), Offset(tl.x + squarePx, tl.y + squarePx * 0.51f), 1.8f)
                drawLine(grain, Offset(tl.x, tl.y + squarePx * 0.81f), Offset(tl.x + squarePx, tl.y + squarePx * 0.84f), 1.2f)
            } else if (set.id == ChessSetId.RONIN) {
                // Subtle sunlit stone courtyard inner border
                val trim = (if (isLight) Color(0xFF4D7853) else Color(0xFFFFFDF7)).copy(alpha = if (isLight) 0.07f else 0.10f)
                drawRect(trim, topLeft = Offset(tl.x + 2f, tl.y + 2f), size = Size(squarePx - 4f, squarePx - 4f), style = Stroke(0.9f))
            }

            // Corner-tucked tabular JetBrains Mono coordinates
            if (showCoordinates) {
                val coordColor = if (isLight) set.coordOnLight else set.coordOnDark
                val style = TextStyle(
                    fontFamily = coordFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.5.sp,
                    color = coordColor,
                )
                if (col == 0) {
                    val rankLabel = ('1'.code + rank).toChar().toString()
                    drawText(
                        textMeasurer = textMeasurer,
                        text = rankLabel,
                        style = style,
                        topLeft = Offset(tl.x + squarePx * 0.07f, tl.y + squarePx * 0.05f),
                    )
                }
                if (row == 7) {
                    val fileLabel = ('a'.code + file).toChar().toString()
                    val measured = textMeasurer.measure(fileLabel, style)
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            tl.x + squarePx - measured.size.width - squarePx * 0.08f,
                            tl.y + squarePx - measured.size.height - squarePx * 0.05f,
                        ),
                    )
                }
            }
        }
    }
}

private fun castleRookFromSquare(move: ChessMove, side: Side): Int = when {
    move.isCastleKingSide && side == Side.WHITE -> Squares.H1
    move.isCastleQueenSide && side == Side.WHITE -> Squares.A1
    move.isCastleKingSide && side == Side.BLACK -> Squares.H8
    else -> Squares.A8
}

private fun castleRookToSquare(move: ChessMove, side: Side): Int = when {
    move.isCastleKingSide && side == Side.WHITE -> Squares.F1
    move.isCastleQueenSide && side == Side.WHITE -> Squares.D1
    move.isCastleKingSide && side == Side.BLACK -> Squares.F8
    else -> Squares.D8
}
