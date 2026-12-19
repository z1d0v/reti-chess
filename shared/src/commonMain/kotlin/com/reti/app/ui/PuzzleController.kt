package com.reti.app.ui

import com.reti.app.audio.HapticsController
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.BoardState
import com.reti.app.chess.ChessMove
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.GameRules
import com.reti.app.chess.MoveGen
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.PuzzleCatalog
import com.reti.app.chess.PuzzleTier
import com.reti.app.chess.Squares
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.GameMode
import com.reti.app.data.GameStore
import com.reti.app.theme.CaptureAnimationStyle
import com.reti.app.theme.ChessSets
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Self-contained controller for Reti's 20 offline tactical puzzles and endgame studies:
 * validates player lines, auto-plays opponent responses after capture choreography finishes,
 * provides square hints, and persists solved IDs locally.
 */
internal class PuzzleController(
    private val scope: CoroutineScope,
    private val ui: MutableStateFlow<GameUiState>,
    private val store: GameStore,
    private val soundEngine: SoundPlayer,
    private val haptics: HapticsController,
    private val nextAnimId: () -> Long,
    private val onClearMainJobs: () -> Unit,
) {
    private var replyJob: Job? = null
    private var activeAnimSkipSignal: CompletableDeferred<Unit>? = null
    private var initialBoard: BoardState = BoardState.INITIAL

    fun cancel() {
        replyJob?.cancel()
        activeAnimSkipSignal = null
    }

    /** Wakes an in-flight post-capture opponent reply wait immediately when the player skips the animation. */
    fun skipActiveCaptureAnimation() {
        activeAnimSkipSignal?.complete(Unit)
    }

    fun startPuzzle(puzzleId: String) {
        val puzzle = PuzzleCatalog.byId(puzzleId) ?: return
        onClearMainJobs()
        replyJob?.cancel()

        val startBoard = runCatching { BoardState.fromFen(puzzle.fen) }.getOrDefault(BoardState.INITIAL)
        initialBoard = startBoard

        ui.update { cur ->
            cur.copy(
                initialFen = startBoard.toFen(),
                board = startBoard,
                mode = GameMode.VS_COMPUTER,
                humanSide = puzzle.playerSide,
                clockPreset = ClockPreset.UNTIMED,
                whiteTimeMs = 0L,
                blackTimeMs = 0L,
                outcome = GameOutcome.IN_PROGRESS,
                selectedSquare = Squares.NONE,
                legalMovesFromSelected = emptyList(),
                lastMove = null,
                moveAnim = null,
                pendingPromotion = null,
                isEngineThinking = false,
                uciHistory = emptyList(),
                sanHistory = emptyList(),
                openingWhisper = "${puzzle.title} · ${puzzle.theme}",
                moveComment = puzzle.prompt,
                moveCommentTag = "${puzzle.theme} · ${puzzle.tier.label}",
                previousMoveComment = null,
                previousMoveCommentTag = null,
                viewingPreviousComment = false,
                coachingHint = null,
                isHintThinking = false,
                studyLabel = null,
                material = GameRules.materialBalance(startBoard, startBoard),
                activeSheet = ActiveSheet.NONE,
                activeAscentRungElo = null,
                gameEndAnimation = null,
                activePuzzle = puzzle,
                puzzleStepIndex = 0,
                puzzleSolved = false,
                puzzleHintSquare = Squares.NONE,
            )
        }
    }

    fun startNextPuzzle(tier: PuzzleTier? = null) {
        val cur = ui.value
        val next = PuzzleCatalog.nextUnsolved(
            solvedIds = cur.solvedPuzzleIds,
            tier = tier,
            afterId = cur.activePuzzle?.id,
        )
        startPuzzle(next.id)
    }

    fun retryCurrentPuzzle() {
        val id = ui.value.activePuzzle?.id ?: return
        startPuzzle(id)
    }

    fun requestHint() {
        val cur = ui.value
        val puzzle = cur.activePuzzle ?: return
        if (cur.puzzleSolved || cur.isEngineThinking) return
        val expectedUci = puzzle.solutionUcis.getOrNull(cur.puzzleStepIndex) ?: return
        val expectedMove = MoveGen.parseUci(cur.board, expectedUci) ?: return
        val hintPiece = cur.board.pieceAt(expectedMove.from) ?: return
        val fromName = Squares.name(expectedMove.from)
        val pieceLabel = when (hintPiece.type) {
            PieceType.PAWN -> "pawn"
            PieceType.KNIGHT -> "knight"
            PieceType.BISHOP -> "bishop"
            PieceType.ROOK -> "rook"
            PieceType.QUEEN -> "queen"
            PieceType.KING -> "king"
        }
        val promoHint = if (expectedMove.promotion != null && expectedMove.promotion != PieceType.QUEEN) {
            " Look closely at the promotion piece."
        } else {
            ""
        }
        haptics.onPickup(cur.settings.hapticsEnabled)
        ui.update {
            it.copy(
                puzzleHintSquare = expectedMove.from,
                selectedSquare = expectedMove.from,
                legalMovesFromSelected = MoveGen.legalMoves(cur.board).filter { m -> m.from == expectedMove.from },
                moveComment = "Hint: Look closely at your $pieceLabel on $fromName.$promoHint",
                moveCommentTag = "Hint · ${puzzle.theme}",
                viewingPreviousComment = false,
            )
        }
    }

    fun handleHumanMove(move: ChessMove, animateGlide: Boolean) {
        val cur = ui.value
        val puzzle = cur.activePuzzle ?: return
        if (cur.puzzleSolved || cur.isEngineThinking) return

        val expectedUci = puzzle.solutionUcis.getOrNull(cur.puzzleStepIndex) ?: return
        val afterCandidate = MoveGen.applyMove(cur.board, move)
        val candidateOutcome = GameRules.evaluateOutcome(afterCandidate)
        val deliversMateOnFinalStep = puzzle.expectMate &&
            cur.puzzleStepIndex == puzzle.solutionUcis.lastIndex &&
            (candidateOutcome == GameOutcome.WHITE_WINS_CHECKMATE || candidateOutcome == GameOutcome.BLACK_WINS_CHECKMATE)

        val isCorrect = move.uci().equals(expectedUci, ignoreCase = true) || deliversMateOnFinalStep
        if (!isCorrect) {
            val san = MoveGen.toSan(cur.board, move)
            val nudge = when {
                move.promotion != null && expectedUci.length == 5 &&
                    move.uci().startsWith(expectedUci.substring(0, 4), ignoreCase = true) ->
                    "Close — right pawn push, but try a different promotion piece."
                puzzle.expectMate ->
                    "$san doesn't finish the attack cleanly. Search for the most forcing move."
                else ->
                    "$san lets the tactic slip. Look for a sharper forcing move or tap Hint."
            }
            haptics.onCapture(cur.settings.hapticsEnabled)
            ui.update {
                it.copy(
                    selectedSquare = Squares.NONE,
                    legalMovesFromSelected = emptyList(),
                    moveComment = nudge,
                    moveCommentTag = "Try again · ${puzzle.theme}",
                    viewingPreviousComment = false,
                )
            }
            return
        }

        val captureStyle = applyStepMove(move = move, animateGlide = animateGlide)
        val nextStep = cur.puzzleStepIndex + 1

        if (nextStep >= puzzle.solutionUcis.size) {
            val updatedSolved = cur.solvedPuzzleIds + puzzle.id
            store.saveSolvedPuzzles(updatedSolved)
            soundEngine.playGameOver(
                isDraw = false,
                enabled = cur.settings.soundEnabled,
                profile = ChessSets.of(cur.settings.activeSet).soundProfile,
            )
            haptics.onCheck(cur.settings.hapticsEnabled)
            ui.update {
                it.copy(
                    puzzleStepIndex = nextStep,
                    puzzleSolved = true,
                    puzzleHintSquare = Squares.NONE,
                    solvedPuzzleIds = updatedSolved,
                    moveComment = puzzle.solvedNote,
                    moveCommentTag = "Solved · ${puzzle.title}",
                    previousMoveComment = null,
                    previousMoveCommentTag = null,
                    viewingPreviousComment = false,
                )
            }
            return
        }

        val remainingPlayerMoves = (puzzle.solutionUcis.size - nextStep + 1) / 2
        val progressText = if (remainingPlayerMoves == 1) {
            "Good move — find the finishing blow."
        } else {
            "Right on track — keep the forcing sequence going."
        }
        ui.update {
            it.copy(
                puzzleStepIndex = nextStep,
                puzzleHintSquare = Squares.NONE,
                isEngineThinking = true,
                moveComment = progressText,
                moveCommentTag = "Correct · ${puzzle.theme}",
                viewingPreviousComment = false,
            )
        }

        val replyUci = puzzle.solutionUcis[nextStep]
        val moveSkipSignal = CompletableDeferred<Unit>()
        activeAnimSkipSignal = moveSkipSignal
        replyJob?.cancel()
        replyJob = scope.launch {
            val curSettings = ui.value.settings
            val setSlideMs = ChessSets.of(curSettings.activeSet).slideDurationMs.toLong()
            val paceMs = if (!curSettings.tableAnimations) {
                280L
            } else {
                when (captureStyle) {
                    CaptureAnimationStyle.RONIN_DUEL -> 1_950L
                    CaptureAnimationStyle.WASHI_ZEN -> 1_380L
                    CaptureAnimationStyle.WALNUT_HEIRLOOM -> 920L
                    CaptureAnimationStyle.FABLE_SCUFFLE -> 820L
                    CaptureAnimationStyle.MODERN_ARCHITECTURAL -> 700L
                    CaptureAnimationStyle.CALM_FADE -> maxOf(440L, setSlideMs + 140L)
                }
            }
            if (paceMs > 0L) {
                withTimeoutOrNull(paceMs) { moveSkipSignal.await() }
            }
            if (!isActive) return@launch
            val snap = ui.value
            if (snap.activePuzzle?.id != puzzle.id) return@launch
            val replyMove = MoveGen.parseUci(snap.board, replyUci)
            if (replyMove != null) {
                applyStepMove(move = replyMove, animateGlide = true)
            }
            ui.update { it.copy(puzzleStepIndex = nextStep + 1, isEngineThinking = false) }
        }
    }

    private fun applyStepMove(move: ChessMove, animateGlide: Boolean): CaptureAnimationStyle {
        val cur = ui.value
        val before = cur.board
        val movedPiece = before.pieceAt(move.from) ?: return CaptureAnimationStyle.CALM_FADE
        val capturedPiece: Piece? = when {
            move.isEnPassant -> Piece(before.turn.opposite(), PieceType.PAWN)
            move.captured != null -> Piece(before.turn.opposite(), move.captured)
            else -> null
        }
        val san = MoveGen.toSan(before, move)
        val after = MoveGen.applyMove(before, move)
        val inCheck = MoveGen.isInCheck(after, after.turn)
        val setSpec = ChessSets.of(cur.settings.activeSet)
        val captureStyle = if (cur.settings.tableAnimations && capturedPiece != null) {
            setSpec.id.captureStyle
        } else {
            CaptureAnimationStyle.CALM_FADE
        }

        when {
            captureStyle == CaptureAnimationStyle.RONIN_DUEL -> {
                soundEngine.playCapture(setSpec.soundProfile, cur.settings.soundEnabled, movedPiece.type)
                haptics.onRoninDuel(cur.settings.hapticsEnabled)
            }
            captureStyle == CaptureAnimationStyle.WASHI_ZEN -> {
                soundEngine.playCapture(setSpec.soundProfile, cur.settings.soundEnabled, movedPiece.type)
                haptics.onMove(cur.settings.hapticsEnabled)
            }
            captureStyle == CaptureAnimationStyle.FABLE_SCUFFLE -> {
                soundEngine.playCapture(setSpec.soundProfile, cur.settings.soundEnabled, movedPiece.type)
                haptics.onFableFight(cur.settings.hapticsEnabled)
            }
            inCheck -> {
                soundEngine.playCheck(cur.settings.soundEnabled)
                haptics.onCheck(cur.settings.hapticsEnabled)
            }
            capturedPiece != null -> {
                if (cur.settings.tableAnimations) {
                    soundEngine.playCapture(setSpec.soundProfile, cur.settings.soundEnabled, movedPiece.type)
                } else {
                    soundEngine.playMove(setSpec.soundProfile, cur.settings.soundEnabled)
                }
                haptics.onCapture(cur.settings.hapticsEnabled)
            }
            else -> {
                soundEngine.playMove(setSpec.soundProfile, cur.settings.soundEnabled)
                haptics.onMove(cur.settings.hapticsEnabled)
            }
        }

        val animEvent = MoveAnimEvent(
            id = nextAnimId(),
            move = move,
            movedPiece = movedPiece,
            capturedPiece = capturedPiece,
            animateGlide = animateGlide,
        )
        ui.update { st ->
            st.copy(
                board = after,
                selectedSquare = Squares.NONE,
                legalMovesFromSelected = emptyList(),
                lastMove = move,
                moveAnim = animEvent,
                pendingPromotion = null,
                uciHistory = st.uciHistory + move.uci(),
                sanHistory = st.sanHistory + san,
                material = GameRules.materialBalance(after, initialBoard),
            )
        }
        return captureStyle
    }
}
