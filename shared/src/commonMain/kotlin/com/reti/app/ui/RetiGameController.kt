package com.reti.app.ui

import com.reti.app.audio.HapticsController
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.AscentEngine
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.AscentRunState
import com.reti.app.chess.BoardState
import com.reti.app.chess.ChessMove
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.GameRules
import com.reti.app.chess.KotlinChessEngine
import com.reti.app.chess.Maia3Engine
import com.reti.app.chess.MaiaModelRunner
import com.reti.app.chess.MoveCommentator
import com.reti.app.chess.MoveGen
import com.reti.app.chess.OpeningBook
import com.reti.app.chess.Piece
import com.reti.app.chess.PieceType
import com.reti.app.chess.PuzzleTier
import com.reti.app.chess.Side
import com.reti.app.chess.Squares
import com.reti.app.data.GameStore
import com.reti.app.data.RetiSettings
import com.reti.app.data.SavedGameSnapshot
import com.reti.app.data.SidePreference
import com.reti.app.theme.CaptureAnimationStyle
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.ChessSets
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random
import kotlin.time.TimeSource

private data class HistoryNode(
    val board: BoardState,
    val move: ChessMove?,
    val uci: String?,
    val san: String?,
    val whiteTimeMs: Long,
    val blackTimeMs: Long,
)

/**
 * Pure-Kotlin, platform-agnostic state holder coordinating chess sessions, AI moves, OTB clocks,
 * commentary, strategic coaching hints, and delegated Ascent & puzzle controllers.
 *
 * All platform capabilities ([store], [soundEngine], [haptics], [maiaModelRunner]) are injected via
 * interfaces so Android (`RetiViewModel`) and future iOS hosts share 100% of game orchestration.
 */
class RetiGameController(
    private val scope: CoroutineScope,
    private val store: GameStore,
    private val soundEngine: SoundPlayer,
    private val haptics: HapticsController,
    maiaModelRunner: MaiaModelRunner,
    private val kotlinEngine: KotlinChessEngine = KotlinChessEngine(),
) {
    private val maia3Engine = Maia3Engine(maiaModelRunner, fallback = kotlinEngine)

    private val history = ArrayList<HistoryNode>()
    private var initialState: BoardState = BoardState.INITIAL
    private var lastSidePreference: SidePreference = SidePreference.WHITE
    private var animCounter = 0L
    private var gameEndNonce = 0L
    private var engineJob: Job? = null
    private var commentaryJob: Job? = null
    private var hintJob: Job? = null
    private var gameEndJob: Job? = null
    private var clockJob: Job? = null
    private var activeAnimSkipSignal: CompletableDeferred<Unit>? = null
    private var requestedHintForPly: Pair<Int, CoachingHint>? = null
    private var lastHumanMoveFollowedHint: Boolean = false
    private var lastLowTimeTickSec = -1L

    private val _ui = MutableStateFlow(GameUiState())
    val ui: StateFlow<GameUiState> = _ui.asStateFlow()

    private val ascentCoordinator = AscentCoordinator(
        scope = scope,
        ui = _ui,
        store = store,
        soundEngine = soundEngine,
        haptics = haptics,
        onStartAscentGame = { rungElo, humanSide, clock ->
            startNewGame(
                mode = GameMode.VS_COMPUTER,
                sidePreference = if (humanSide == Side.WHITE) SidePreference.WHITE else SidePreference.BLACK,
                difficulty = AscentEngine.closestDifficulty(rungElo),
                clockPreset = clock,
                initialFen = BoardState.INITIAL_FEN,
                studyLabel = null,
                persist = true,
                ascentRungElo = rungElo,
            )
        },
        onPersistCurrentGame = ::persistCurrentGame,
    )

    private val puzzleController = PuzzleController(
        scope = scope,
        ui = _ui,
        store = store,
        soundEngine = soundEngine,
        haptics = haptics,
        nextAnimId = { ++animCounter },
        onClearMainJobs = {
            engineJob?.cancel()
            commentaryJob?.cancel()
            hintJob?.cancel()
            gameEndJob?.cancel()
            clearTransientTurnSignals()
            ascentCoordinator.clearCurrentGameSamples()
            history.clear()
        },
    )

    init {
        val settings = store.loadSettings()
        val savedAscentRun = store.loadAscentRun()
        val savedAscentRecord = store.loadAscentRecord()
        val solvedPuzzles = store.loadSolvedPuzzles()
        val saved = store.loadGame()
        if (saved != null) {
            restoreSavedGame(saved, settings, savedAscentRun, savedAscentRecord, solvedPuzzles)
        } else {
            _ui.update {
                it.copy(
                    settings = settings,
                    ascentRun = savedAscentRun,
                    ascentRecord = savedAscentRecord,
                    solvedPuzzleIds = solvedPuzzles,
                )
            }
            startNewGame(
                mode = GameMode.VS_COMPUTER,
                sidePreference = SidePreference.WHITE,
                difficulty = Difficulty.CASUAL,
                clockPreset = ClockPreset.UNTIMED,
                persist = true,
            )
        }
        startClockLoop()
    }

    fun dispose() {
        engineJob?.cancel()
        commentaryJob?.cancel()
        hintJob?.cancel()
        gameEndJob?.cancel()
        clockJob?.cancel()
        clearTransientTurnSignals()
        ascentCoordinator.cancel()
        puzzleController.cancel()
        soundEngine.release()
        maia3Engine.close()
    }

    private fun clearTransientTurnSignals() {
        activeAnimSkipSignal = null
        requestedHintForPly = null
        lastHumanMoveFollowedHint = false
    }

    // -------------------------------------------------------------------------
    // Sheets, Settings & View Controls
    // -------------------------------------------------------------------------

    fun openSheet(sheet: ActiveSheet) {
        _ui.update { it.copy(activeSheet = sheet, selectedSquare = Squares.NONE, legalMovesFromSelected = emptyList()) }
    }

    fun closeSheet() {
        _ui.update { it.copy(activeSheet = ActiveSheet.NONE) }
    }

    fun selectChessSet(setId: ChessSetId) = updateSettings { it.copy(activeSet = setId) }
    fun selectEngineKind(kind: EngineKind) = updateSettings { it.copy(engineKind = kind) }
    fun setSoundEnabled(enabled: Boolean) = updateSettings { it.copy(soundEnabled = enabled) }
    fun setHapticsEnabled(enabled: Boolean) = updateSettings { it.copy(hapticsEnabled = enabled) }
    fun setTableAnimations(enabled: Boolean) = updateSettings { it.copy(tableAnimations = enabled) }
    fun setShowCoordinates(show: Boolean) = updateSettings { it.copy(showCoordinates = show) }
    fun setShowLegalHints(show: Boolean) = updateSettings { it.copy(showLegalHints = show) }
    fun toggleZenMode() = updateSettings { it.copy(zenMode = !it.zenMode) }
    fun setMatchAppIcon(match: Boolean) = updateSettings { it.copy(matchAppIcon = match) }

    fun setMoveCommentary(enabled: Boolean) {
        updateSettings { it.copy(moveCommentary = enabled) }
        if (enabled && _ui.value.moveComment == null) {
            recomputeCurrentCommentary()
        }
    }

    fun setCoachingHints(enabled: Boolean) {
        updateSettings { it.copy(coachingHints = enabled) }
        if (!enabled) {
            hintJob?.cancel()
            _ui.update { it.copy(coachingHint = null, isHintThinking = false) }
        }
    }

    fun showPreviousComment() {
        _ui.update { st -> if (st.canSwipeToPreviousComment) st.copy(viewingPreviousComment = true) else st }
    }

    fun showCurrentComment() {
        _ui.update { st -> if (st.viewingPreviousComment) st.copy(viewingPreviousComment = false) else st }
    }

    fun toggleCommentView() {
        _ui.update { st -> if (st.canSwipeToPreviousComment) st.copy(viewingPreviousComment = !st.viewingPreviousComment) else st }
    }

    private fun updateSettings(transform: (RetiSettings) -> RetiSettings) {
        _ui.update { state ->
            val next = transform(state.settings)
            store.saveSettings(next)
            state.copy(settings = next)
        }
    }

    // -------------------------------------------------------------------------
    // Delegated Ascent & Puzzle Controls
    // -------------------------------------------------------------------------

    fun startAscent(startElo: Int, clockPreset: ClockPreset) =
        ascentCoordinator.startAscent(startElo, clockPreset)

    fun replayAscentSameSetup() = ascentCoordinator.replaySameSetup()
    fun endAscentRun() = ascentCoordinator.endRun()
    fun launchNextAscentRungOrOpenSheet() = ascentCoordinator.launchNextRungOrOpenSheet()
    fun replayAscentCeremony() = ascentCoordinator.replayCeremony()
    fun dismissAscentCeremony() = ascentCoordinator.dismissCeremony()

    fun dismissGameEndAnimation() {
        gameEndJob?.cancel()
        _ui.update { it.copy(gameEndAnimation = null) }
    }

    /**
     * Immediately wakes any pending post-capture pacing wait (engine reply, game-end overlay,
     * Ascent finale, or puzzle reply) when the user taps to skip an ongoing fight animation.
     */
    fun skipActiveCaptureAnimation() {
        activeAnimSkipSignal?.complete(Unit)
        puzzleController.skipActiveCaptureAnimation()
    }

    fun startPuzzle(puzzleId: String) = puzzleController.startPuzzle(puzzleId)
    fun startNextPuzzle(tier: PuzzleTier? = null) = puzzleController.startNextPuzzle(tier)
    fun retryCurrentPuzzle() = puzzleController.retryCurrentPuzzle()
    fun requestPuzzleHint() = puzzleController.requestHint()

    // -------------------------------------------------------------------------
    // Strategic & Tactical Coaching Hint (Casual vs-Computer Only)
    // -------------------------------------------------------------------------

    fun requestCoachingHint() {
        val cur = _ui.value
        if (!cur.canRequestCoachingHint) return

        // Tapping Hint again toggles/clears an already visible coaching hint cleanly
        if (cur.coachingHint != null) {
            _ui.update { it.copy(coachingHint = null) }
            return
        }

        hintJob?.cancel()
        val expectedPly = cur.uciHistory.size
        val hashes = history.mapTo(HashSet(history.size)) { it.board.zobristHash }
        haptics.onPickup(cur.settings.hapticsEnabled)
        _ui.update { it.copy(isHintThinking = true, viewingPreviousComment = false) }

        hintJob = scope.launch {
            val hint = withContext(Dispatchers.Default) {
                val move = kotlinEngine.chooseMove(
                    state = cur.board,
                    playedUciMoves = cur.uciHistory,
                    initialFen = cur.initialFen,
                    difficulty = Difficulty.STRONG,
                    positionHistoryHashes = hashes,
                ) ?: return@withContext null
                val san = MoveGen.toSan(cur.board, move)
                val explanation = MoveCommentator.explainHint(
                    before = cur.board,
                    move = move,
                    san = san,
                    playedUciMoves = cur.uciHistory,
                    initialFen = cur.initialFen,
                )
                CoachingHint(from = move.from, to = move.to, san = san, explanation = explanation)
            }
            if (!isActive) return@launch
            _ui.update { st ->
                if (st.uciHistory.size == expectedPly && !st.isPuzzleMode && st.isHumanTurn) {
                    if (hint != null) {
                        requestedHintForPly = expectedPly to hint
                    }
                    st.copy(coachingHint = hint, isHintThinking = false)
                } else {
                    st.copy(isHintThinking = false)
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Game Lifecycle & Undo
    // -------------------------------------------------------------------------

    fun startNewGame(
        mode: GameMode,
        sidePreference: SidePreference,
        difficulty: Difficulty,
        clockPreset: ClockPreset,
        initialFen: String = BoardState.INITIAL_FEN,
        studyLabel: String? = null,
        persist: Boolean = true,
        ascentRungElo: Int? = null,
    ) {
        engineJob?.cancel()
        hintJob?.cancel()
        gameEndJob?.cancel()
        clearTransientTurnSignals()
        puzzleController.cancel()
        ascentCoordinator.clearCurrentGameSamples()

        val resolvedSide = if (mode == GameMode.VS_COMPUTER) {
            sidePreference.resolve(Random.nextBoolean())
        } else {
            Side.WHITE
        }
        if (ascentRungElo == null && studyLabel == null) {
            lastSidePreference = sidePreference
        }
        val startBoard = runCatching { BoardState.fromFen(initialFen) }.getOrDefault(BoardState.INITIAL)
        initialState = startBoard
        history.clear()
        history.add(
            HistoryNode(
                board = startBoard,
                move = null,
                uci = null,
                san = null,
                whiteTimeMs = clockPreset.initialMs,
                blackTimeMs = clockPreset.initialMs,
            ),
        )
        lastLowTimeTickSec = -1L

        _ui.update { cur ->
            cur.copy(
                initialFen = startBoard.toFen(),
                board = startBoard,
                mode = mode,
                humanSide = resolvedSide,
                difficulty = difficulty,
                clockPreset = clockPreset,
                whiteTimeMs = clockPreset.initialMs,
                blackTimeMs = clockPreset.initialMs,
                outcome = GameOutcome.IN_PROGRESS,
                selectedSquare = Squares.NONE,
                legalMovesFromSelected = emptyList(),
                lastMove = null,
                moveAnim = null,
                pendingPromotion = null,
                isEngineThinking = false,
                uciHistory = emptyList(),
                sanHistory = emptyList(),
                openingWhisper = studyLabel,
                moveComment = MoveCommentator.initialComment(startBoard.toFen(), studyLabel),
                moveCommentTag = null,
                previousMoveComment = null,
                previousMoveCommentTag = null,
                viewingPreviousComment = false,
                coachingHint = null,
                isHintThinking = false,
                studyLabel = studyLabel,
                material = GameRules.materialBalance(startBoard, startBoard),
                activeSheet = ActiveSheet.NONE,
                activeAscentRungElo = ascentRungElo,
                gameEndAnimation = null,
                activePuzzle = null,
                puzzleStepIndex = 0,
                puzzleSolved = false,
                puzzleHintSquare = Squares.NONE,
            )
        }

        if (persist) persistCurrentGame()
        maybeTriggerEngineMove()
    }

    fun startReti1921Study() {
        startNewGame(
            mode = GameMode.VS_COMPUTER,
            sidePreference = SidePreference.WHITE,
            difficulty = Difficulty.MASTER,
            clockPreset = ClockPreset.UNTIMED,
            initialFen = BoardState.RETI_1921_STUDY_FEN,
            studyLabel = "1921 Réti Study · White to move and draw",
            persist = true,
        )
    }

    fun rematchSwapColors() {
        val cur = _ui.value
        val nextSidePref = if (cur.mode == GameMode.VS_COMPUTER) {
            if (cur.humanSide == Side.WHITE) SidePreference.BLACK else SidePreference.WHITE
        } else {
            SidePreference.WHITE
        }
        startNewGame(
            mode = cur.mode,
            sidePreference = nextSidePref,
            difficulty = cur.difficulty,
            clockPreset = cur.clockPreset,
            initialFen = if (cur.studyLabel != null) cur.initialFen else BoardState.INITIAL_FEN,
            studyLabel = cur.studyLabel,
            persist = true,
        )
    }

    /** Long-press `+ Play` shortcut: immediately starts a fresh round of the exact same mode without opening the menu. */
    fun quickRestartLastMode() {
        val cur = _ui.value
        haptics.onPickup(cur.settings.hapticsEnabled)
        when {
            cur.isPuzzleMode -> {
                if (cur.puzzleSolved) {
                    puzzleController.startNextPuzzle(cur.activePuzzle?.tier)
                } else {
                    puzzleController.retryCurrentPuzzle()
                }
            }
            cur.studyLabel != null -> startReti1921Study()
            cur.isAscentGame -> {
                val run = cur.ascentRun
                when {
                    run?.isFinished == true -> ascentCoordinator.replaySameSetup()
                    cur.outcome.isOver -> ascentCoordinator.launchNextRungOrOpenSheet()
                    else -> openSheet(ActiveSheet.ASCENT)
                }
            }
            else -> startNewGame(
                mode = cur.mode,
                sidePreference = if (cur.mode == GameMode.VS_COMPUTER) lastSidePreference else SidePreference.WHITE,
                difficulty = cur.difficulty,
                clockPreset = cur.clockPreset,
                persist = true,
            )
        }
    }

    fun undoMove() {
        val cur = _ui.value
        if (!cur.allowsUndo || cur.isEngineThinking || history.size <= 1) return
        hintJob?.cancel()
        gameEndJob?.cancel()
        clearTransientTurnSignals()

        var targetIndex = history.size - 1
        if (targetIndex > 0 && history[targetIndex].board.turn == cur.humanSide) {
            targetIndex -= 2
        } else if (targetIndex > 0) {
            targetIndex -= 1
        }
        if (targetIndex < 0) targetIndex = 0
        if (cur.humanSide == Side.BLACK && targetIndex == 0) {
            startNewGame(
                mode = cur.mode,
                sidePreference = SidePreference.BLACK,
                difficulty = cur.difficulty,
                clockPreset = cur.clockPreset,
                initialFen = cur.initialFen,
                studyLabel = cur.studyLabel,
            )
            return
        }

        while (history.size - 1 > targetIndex) {
            history.removeAt(history.size - 1)
        }
        val top = history.last()
        val ucis = history.mapNotNull { it.uci }
        val sans = history.mapNotNull { it.san }
        val opening = cur.studyLabel ?: OpeningBook.identify(ucis, cur.initialFen)?.name

        _ui.update { state ->
            state.copy(
                board = top.board,
                whiteTimeMs = top.whiteTimeMs,
                blackTimeMs = top.blackTimeMs,
                outcome = GameOutcome.IN_PROGRESS,
                selectedSquare = Squares.NONE,
                legalMovesFromSelected = emptyList(),
                lastMove = top.move,
                moveAnim = null,
                pendingPromotion = null,
                uciHistory = ucis,
                sanHistory = sans,
                openingWhisper = opening,
                moveComment = if (history.size <= 1) {
                    MoveCommentator.initialComment(cur.initialFen, cur.studyLabel)
                } else {
                    null
                },
                moveCommentTag = null,
                previousMoveComment = null,
                previousMoveCommentTag = null,
                viewingPreviousComment = false,
                coachingHint = null,
                isHintThinking = false,
                gameEndAnimation = null,
                material = GameRules.materialBalance(top.board, initialState),
            )
        }
        recomputeCurrentCommentary()
        persistCurrentGame()
    }

    /** Subtle haptic tick when long-pressing the active King crosses the resign-hold threshold. */
    fun onKingLongPressFeedback() {
        haptics.onMove(_ui.value.settings.hapticsEnabled)
    }

    /** Tips the active player's King to resign the current non-puzzle game. */
    fun resignCurrentGame() {
        val cur = _ui.value
        if (!cur.canResign) return

        engineJob?.cancel()
        hintJob?.cancel()
        commentaryJob?.cancel()
        gameEndJob?.cancel()
        clearTransientTurnSignals()

        val resigning = cur.resigningSide
        val resignOutcome = if (resigning == Side.WHITE) {
            GameOutcome.BLACK_WINS_RESIGNATION
        } else {
            GameOutcome.WHITE_WINS_RESIGNATION
        }
        val finalNote = if (cur.settings.moveCommentary) {
            if (resigning == Side.WHITE) {
                "White tips the king and concedes the board."
            } else {
                "Black tips the king and concedes the board."
            }
        } else {
            null
        }

        _ui.update {
            it.copy(
                outcome = resignOutcome,
                isEngineThinking = false,
                isHintThinking = false,
                coachingHint = null,
                selectedSquare = Squares.NONE,
                legalMovesFromSelected = emptyList(),
                pendingPromotion = null,
                activeSheet = ActiveSheet.NONE,
                moveComment = finalNote,
                moveCommentTag = null,
                viewingPreviousComment = false,
            )
        }

        persistCurrentGame()
        ascentCoordinator.recordActiveGameOutcome(
            outcome = resignOutcome,
            humanSide = cur.humanSide,
            moveCount = (cur.uciHistory.size + 1) / 2,
            ceremonyDelayMs = 0L,
            onRunContinues = {
                scheduleGameEndAnimation(resignOutcome, cur.mode, cur.humanSide, delayMs = 0L)
            },
        )
    }

    // -------------------------------------------------------------------------
    // Board Interaction (Tap + Drag + Inline Promotion)
    // -------------------------------------------------------------------------

    fun onPiecePickup(square: Int) {
        val cur = _ui.value
        if (!cur.isHumanTurn) return
        val piece = cur.board.pieceAt(square) ?: return
        if (piece.side != cur.board.turn) return

        val moves = MoveGen.legalMoves(cur.board).filter { it.from == square }
        haptics.onPickup(cur.settings.hapticsEnabled)
        _ui.update { it.copy(selectedSquare = square, legalMovesFromSelected = moves) }
    }

    fun onSquareTap(square: Int) {
        val cur = _ui.value
        if (!cur.isHumanTurn) return

        if (cur.selectedSquare != Squares.NONE) {
            val matching = cur.legalMovesFromSelected.filter { it.to == square }
            if (matching.isNotEmpty()) {
                attemptMoveInternal(cur.selectedSquare, square, matching, animateGlide = true)
                return
            }
            if (square == cur.selectedSquare) {
                _ui.update { it.copy(selectedSquare = Squares.NONE, legalMovesFromSelected = emptyList()) }
                return
            }
        }

        val piece = cur.board.pieceAt(square)
        if (piece != null && piece.side == cur.board.turn) {
            val moves = MoveGen.legalMoves(cur.board).filter { it.from == square }
            haptics.onPickup(cur.settings.hapticsEnabled)
            _ui.update { it.copy(selectedSquare = square, legalMovesFromSelected = moves) }
        } else {
            _ui.update { it.copy(selectedSquare = Squares.NONE, legalMovesFromSelected = emptyList()) }
        }
    }

    fun onDragMoveAttempt(from: Int, to: Int) {
        val cur = _ui.value
        if (!cur.isHumanTurn) return
        val matching = MoveGen.legalMoves(cur.board).filter { it.from == from && it.to == to }
        if (matching.isNotEmpty()) {
            val runCaptureChoreo = cur.settings.tableAnimations &&
                cur.settings.activeSet.hasCustomCaptureAnimation &&
                matching.first().isCapture
            attemptMoveInternal(from, to, matching, animateGlide = runCaptureChoreo)
        } else {
            _ui.update { it.copy(selectedSquare = Squares.NONE, legalMovesFromSelected = emptyList()) }
        }
    }

    fun onPromotionSelect(pieceType: PieceType) {
        val cur = _ui.value
        val pending = cur.pendingPromotion ?: return
        val chosen = MoveGen.legalMoves(cur.board).firstOrNull {
            it.from == pending.from && it.to == pending.to && it.promotion == pieceType
        }
        _ui.update { it.copy(pendingPromotion = null) }
        if (chosen != null) {
            if (cur.isPuzzleMode) {
                puzzleController.handleHumanMove(chosen, animateGlide = true)
            } else {
                commitMove(chosen, animateGlide = true)
            }
        }
    }

    fun onPromotionDismiss() {
        _ui.update { it.copy(pendingPromotion = null, selectedSquare = Squares.NONE, legalMovesFromSelected = emptyList()) }
    }

    private fun attemptMoveInternal(
        from: Int,
        to: Int,
        matching: List<ChessMove>,
        animateGlide: Boolean,
    ) {
        if (matching.size > 1 && matching.any { it.promotion != null }) {
            _ui.update {
                it.copy(
                    pendingPromotion = PendingPromotion(from = from, to = to, side = it.board.turn),
                    selectedSquare = Squares.NONE,
                    legalMovesFromSelected = emptyList(),
                )
            }
            return
        }
        if (_ui.value.isPuzzleMode) {
            puzzleController.handleHumanMove(matching.first(), animateGlide = animateGlide)
        } else {
            commitMove(matching.first(), animateGlide = animateGlide)
        }
    }

    private fun commitMove(move: ChessMove, animateGlide: Boolean) {
        val cur = _ui.value
        if (cur.outcome.isOver) return
        hintJob?.cancel()

        val before = cur.board
        if (cur.isAscentGame && before.turn == cur.humanSide) {
            ascentCoordinator.recordHumanMoveForQuality(before, move)
        }
        val movedPiece = before.pieceAt(move.from) ?: return
        val capturedPiece: Piece? = when {
            move.isEnPassant -> Piece(before.turn.opposite(), PieceType.PAWN)
            move.captured != null -> Piece(before.turn.opposite(), move.captured)
            else -> null
        }

        val allLegalBefore = MoveGen.legalMoves(before)
        val san = MoveGen.toSan(before, move, allLegalBefore)
        val uci = move.uci()
        val after = MoveGen.applyMove(before, move)

        var wMs = cur.whiteTimeMs
        var bMs = cur.blackTimeMs
        if (cur.clockPreset.isTimed && cur.uciHistory.isNotEmpty()) {
            if (before.turn == Side.WHITE) wMs += cur.clockPreset.incrementMs else bMs += cur.clockPreset.incrementMs
        }

        history.add(
            HistoryNode(
                board = after,
                move = move,
                uci = uci,
                san = san,
                whiteTimeMs = wMs,
                blackTimeMs = bMs,
            ),
        )

        val repCount = history.count { it.board.zobristHash == after.zobristHash }
        val legalAfter = MoveGen.legalMoves(after)
        val outcome = GameRules.evaluateOutcome(after, repetitionCount = repCount, legalMoves = legalAfter)
        val inCheck = MoveGen.isInCheck(after, after.turn)

        val ucis = cur.uciHistory + uci
        val sans = cur.sanHistory + san
        val opening = cur.studyLabel ?: OpeningBook.identify(ucis, cur.initialFen)?.name
        val setSpec = ChessSets.of(cur.settings.activeSet)
        val captureStyle = if (cur.settings.tableAnimations && capturedPiece != null) {
            setSpec.id.captureStyle
        } else {
            CaptureAnimationStyle.CALM_FADE
        }

        triggerMoveFeedback(outcome.isOver, captureStyle, inCheck, move.isCastle, capturedPiece != null, setSpec.soundProfile, movedPiece.type)

        val animEvent = MoveAnimEvent(
            id = ++animCounter,
            move = move,
            movedPiece = movedPiece,
            capturedPiece = capturedPiece,
            animateGlide = animateGlide,
        )
        val moveTag = buildCommentTag(cur, before.turn, san)
        val isHumanVsAiMove = cur.mode == GameMode.VS_COMPUTER && before.turn == cur.humanSide
        val isAiVsHumanMove = cur.mode == GameMode.VS_COMPUTER && before.turn != cur.humanSide
        val plyBeforeMove = cur.uciHistory.size
        val hintedForTurn = cur.coachingHint
            ?: requestedHintForPly?.takeIf { it.first == plyBeforeMove }?.second
        val followedHint = isHumanVsAiMove &&
            hintedForTurn != null &&
            move.from == hintedForTurn.from &&
            move.to == hintedForTurn.to &&
            san == hintedForTurn.san

        requestedHintForPly = null
        val stayOnHumanMove = isAiVsHumanMove && !outcome.isOver && !lastHumanMoveFollowedHint
        lastHumanMoveFollowedHint = if (isHumanVsAiMove) followedHint else false

        val moveSkipSignal = CompletableDeferred<Unit>()
        activeAnimSkipSignal = moveSkipSignal

        _ui.update { state ->
            state.copy(
                board = after,
                whiteTimeMs = wMs,
                blackTimeMs = bMs,
                outcome = outcome,
                selectedSquare = Squares.NONE,
                legalMovesFromSelected = emptyList(),
                lastMove = move,
                moveAnim = animEvent,
                pendingPromotion = null,
                uciHistory = ucis,
                sanHistory = sans,
                openingWhisper = opening,
                moveComment = if (outcome.isOver) null else state.moveComment,
                moveCommentTag = if (outcome.isOver) null else state.moveCommentTag,
                viewingPreviousComment = if (outcome.isOver || followedHint) false else state.viewingPreviousComment,
                coachingHint = null,
                isHintThinking = false,
                material = GameRules.materialBalance(after, initialState),
            )
        }

        persistCurrentGame()
        // When the player follows a Coaching Hint they already read, skip generating a redundant
        // commentary card for that hinted move (unless it finishes the game) so the readout stays
        // focused on the AI's latest reply.
        if (!followedHint || outcome.isOver) {
            scheduleMoveCommentary(
                before = before,
                move = move,
                after = after,
                san = san,
                moveTag = moveTag,
                playedUcis = ucis,
                initialFen = cur.initialFen,
                outcome = outcome,
                studyLabel = cur.studyLabel,
                stayOnHumanMove = stayOnHumanMove,
            )
        }
        if (outcome.isOver) {
            val endDelayMs = if (!cur.settings.tableAnimations) {
                160L
            } else {
                when (captureStyle) {
                    CaptureAnimationStyle.RONIN_DUEL -> 1_880L
                    CaptureAnimationStyle.WASHI_ZEN -> 1_340L
                    CaptureAnimationStyle.WALNUT_HEIRLOOM -> 880L
                    CaptureAnimationStyle.FABLE_SCUFFLE -> 700L
                    CaptureAnimationStyle.MODERN_ARCHITECTURAL -> 660L
                    CaptureAnimationStyle.CALM_FADE -> (setSpec.slideDurationMs + 90).toLong()
                }
            }
            ascentCoordinator.recordActiveGameOutcome(
                outcome = outcome,
                humanSide = cur.humanSide,
                moveCount = (ucis.size + 1) / 2,
                ceremonyDelayMs = endDelayMs,
                skipSignal = moveSkipSignal,
                onRunContinues = {
                    scheduleGameEndAnimation(
                        outcome = outcome,
                        mode = cur.mode,
                        humanSide = cur.humanSide,
                        delayMs = endDelayMs,
                        skipSignal = moveSkipSignal,
                    )
                },
            )
        } else {
            maybeTriggerEngineMove(afterCaptureStyle = captureStyle, skipSignal = moveSkipSignal)
        }
    }

    private fun scheduleGameEndAnimation(
        outcome: GameOutcome,
        mode: GameMode,
        humanSide: Side,
        delayMs: Long,
        skipSignal: CompletableDeferred<Unit>? = null,
    ) {
        gameEndJob?.cancel()
        gameEndJob = scope.launch {
            if (delayMs > 0L) {
                if (skipSignal != null) {
                    withTimeoutOrNull(delayMs) { skipSignal.await() }
                } else {
                    delay(delayMs)
                }
            }
            if (!isActive) return@launch
            val snap = _ui.value
            if (!snap.outcome.isOver || snap.ascentCeremony != null || snap.isPuzzleMode) return@launch
            val anim = resolveGameEndAnimation(
                outcome = outcome,
                mode = mode,
                humanSide = humanSide,
                setId = snap.settings.activeSet,
                nonce = ++gameEndNonce,
            ) ?: return@launch
            val activeSpec = ChessSets.of(snap.settings.activeSet)
            soundEngine.playGameOver(
                isDraw = anim.kind == GameEndKind.DRAW,
                enabled = snap.settings.soundEnabled,
                profile = if (snap.settings.tableAnimations) activeSpec.soundProfile else null,
                isDefeat = anim.kind == GameEndKind.DEFEAT,
                isCheckmate = anim.isCheckmate,
            )
            haptics.onCheck(snap.settings.hapticsEnabled)
            if (snap.settings.tableAnimations) {
                _ui.update { st ->
                    if (st.outcome.isOver && st.ascentCeremony == null && !st.isPuzzleMode) {
                        st.copy(gameEndAnimation = anim)
                    } else {
                        st
                    }
                }
            }
        }
    }

    private fun triggerMoveFeedback(
        isGameOver: Boolean,
        captureStyle: CaptureAnimationStyle,
        inCheck: Boolean,
        isCastle: Boolean,
        isCapture: Boolean,
        soundProfile: com.reti.app.theme.SoundProfile,
        attackerType: PieceType,
    ) {
        val settings = _ui.value.settings
        when {
            captureStyle == CaptureAnimationStyle.RONIN_DUEL -> {
                soundEngine.playCapture(soundProfile, settings.soundEnabled, attackerType)
                haptics.onRoninDuel(settings.hapticsEnabled)
            }
            captureStyle == CaptureAnimationStyle.WASHI_ZEN -> {
                soundEngine.playCapture(soundProfile, settings.soundEnabled, attackerType)
                haptics.onMove(settings.hapticsEnabled)
            }
            captureStyle == CaptureAnimationStyle.FABLE_SCUFFLE -> {
                soundEngine.playCapture(soundProfile, settings.soundEnabled, attackerType)
                haptics.onFableFight(settings.hapticsEnabled)
            }
            !isGameOver && inCheck -> {
                soundEngine.playCheck(settings.soundEnabled)
                haptics.onCheck(settings.hapticsEnabled)
            }
            isCastle -> {
                soundEngine.playCastle(settings.soundEnabled)
                haptics.onMove(settings.hapticsEnabled)
            }
            isCapture -> {
                if (settings.tableAnimations) {
                    soundEngine.playCapture(soundProfile, settings.soundEnabled, attackerType)
                } else {
                    soundEngine.playMove(soundProfile, settings.soundEnabled)
                }
                haptics.onCapture(settings.hapticsEnabled)
            }
            else -> {
                soundEngine.playMove(soundProfile, settings.soundEnabled)
                haptics.onMove(settings.hapticsEnabled)
            }
        }
    }

    // -------------------------------------------------------------------------
    // Move Commentary & Previous-Move Recall
    // -------------------------------------------------------------------------

    private fun buildCommentTag(state: GameUiState, mover: Side, san: String): String {
        val actor = when (state.mode) {
            GameMode.VS_COMPUTER -> when {
                mover == state.humanSide -> "Your move"
                state.activeAscentRungElo != null -> "Bot ${state.activeAscentRungElo}"
                state.studyLabel != null || state.settings.engineKind == EngineKind.KOTLIN -> "Reti"
                else -> "Maia-3"
            }
            GameMode.PASS_AND_PLAY, GameMode.TABLETOP -> if (mover == Side.WHITE) "White" else "Black"
        }
        return "$actor · $san"
    }

    private fun scheduleMoveCommentary(
        before: BoardState,
        move: ChessMove,
        after: BoardState,
        san: String,
        moveTag: String,
        playedUcis: List<String>,
        initialFen: String,
        outcome: GameOutcome,
        studyLabel: String?,
        stayOnHumanMove: Boolean = false,
    ) {
        commentaryJob?.cancel()
        if (!_ui.value.settings.moveCommentary) return
        val expectedPly = playedUcis.size
        val prevNodeBefore = if (history.size >= 3) history[history.size - 3] else null
        val prevNodeAfter = if (history.size >= 3) history[history.size - 2] else null
        val prevMove = prevNodeAfter?.move
        val prevSan = prevNodeAfter?.san
        val snapshot = _ui.value
        val prevTag = if (prevNodeBefore != null && prevMove != null && prevSan != null) {
            buildCommentTag(snapshot, prevNodeBefore.board.turn, prevSan)
        } else {
            null
        }
        val existingPreviousReusable = prevTag != null && (
            (snapshot.moveComment != null && snapshot.moveCommentTag == prevTag) ||
                (snapshot.previousMoveComment != null && snapshot.previousMoveCommentTag == prevTag)
            )
        val needPreviousBackfill = prevTag != null && !existingPreviousReusable
        val prevUcis = if (needPreviousBackfill) playedUcis.dropLast(1) else emptyList()

        commentaryJob = scope.launch {
            val (comment, prevBackfill) = withContext(Dispatchers.Default) {
                val curText = MoveCommentator.commentOnMove(
                    before = before,
                    move = move,
                    after = after,
                    san = san,
                    playedUciMoves = playedUcis,
                    initialFen = initialFen,
                    outcome = outcome,
                    studyLabel = studyLabel,
                )
                val backfilled = if (needPreviousBackfill) {
                    MoveCommentator.commentOnMove(
                        before = prevNodeBefore!!.board,
                        move = prevMove!!,
                        after = prevNodeAfter!!.board,
                        san = prevSan!!,
                        playedUciMoves = prevUcis,
                        initialFen = initialFen,
                        outcome = GameOutcome.IN_PROGRESS,
                        studyLabel = studyLabel,
                    )
                } else {
                    null
                }
                curText to backfilled
            }
            if (!isActive) return@launch
            _ui.update { st ->
                if (st.uciHistory.size == expectedPly && !st.isPuzzleMode) {
                    val promotedPrevComment = when {
                        prevTag == null -> null
                        st.moveComment != null && st.moveCommentTag == prevTag -> st.moveComment
                        st.previousMoveComment != null && st.previousMoveCommentTag == prevTag -> st.previousMoveComment
                        else -> prevBackfill
                    }
                    val promotedPrevTag = if (promotedPrevComment != null) prevTag else null
                    st.copy(
                        moveComment = comment,
                        moveCommentTag = moveTag,
                        previousMoveComment = promotedPrevComment,
                        previousMoveCommentTag = promotedPrevTag,
                        viewingPreviousComment = stayOnHumanMove && promotedPrevComment != null,
                    )
                } else {
                    st
                }
            }
        }
    }

    private fun recomputeCurrentCommentary() {
        val cur = _ui.value
        if (!cur.settings.moveCommentary || cur.isPuzzleMode) return
        if (cur.outcome == GameOutcome.WHITE_WINS_RESIGNATION || cur.outcome == GameOutcome.BLACK_WINS_RESIGNATION) {
            val resignNote = if (cur.outcome == GameOutcome.WHITE_WINS_RESIGNATION) {
                "Black tips the king and concedes the board."
            } else {
                "White tips the king and concedes the board."
            }
            _ui.update {
                it.copy(
                    moveComment = resignNote,
                    moveCommentTag = null,
                    viewingPreviousComment = false,
                )
            }
            return
        }
        if (history.size < 2) {
            _ui.update {
                it.copy(
                    moveComment = MoveCommentator.initialComment(cur.initialFen, cur.studyLabel),
                    moveCommentTag = null,
                    previousMoveComment = null,
                    previousMoveCommentTag = null,
                    viewingPreviousComment = false,
                )
            }
            return
        }
        val prev = history[history.size - 2]
        val top = history.last()
        val lastMove = top.move ?: return
        val lastSan = top.san ?: return
        scheduleMoveCommentary(
            before = prev.board,
            move = lastMove,
            after = top.board,
            san = lastSan,
            moveTag = buildCommentTag(cur, prev.board.turn, lastSan),
            playedUcis = cur.uciHistory,
            initialFen = cur.initialFen,
            outcome = cur.outcome,
            studyLabel = cur.studyLabel,
        )
    }

    // -------------------------------------------------------------------------
    // Computer Opponent & OTB Clock
    // -------------------------------------------------------------------------

    private fun maybeTriggerEngineMove(
        afterCaptureStyle: CaptureAnimationStyle = CaptureAnimationStyle.CALM_FADE,
        skipSignal: CompletableDeferred<Unit>? = null,
    ) {
        val cur = _ui.value
        if (cur.isPuzzleMode || cur.mode != GameMode.VS_COMPUTER || cur.outcome.isOver || cur.board.turn == cur.humanSide) {
            return
        }

        engineJob?.cancel()
        engineJob = scope.launch {
            _ui.update { it.copy(isEngineThinking = true) }

            val startMark = TimeSource.Monotonic.markNow()
            val setSlideMs = ChessSets.of(cur.settings.activeSet).slideDurationMs.toLong()
            val minPaceMs = if (!cur.settings.tableAnimations) {
                280L
            } else {
                when (afterCaptureStyle) {
                    CaptureAnimationStyle.RONIN_DUEL -> 1_960L
                    CaptureAnimationStyle.WASHI_ZEN -> 1_380L
                    CaptureAnimationStyle.WALNUT_HEIRLOOM -> 920L
                    CaptureAnimationStyle.FABLE_SCUFFLE -> 840L
                    CaptureAnimationStyle.MODERN_ARCHITECTURAL -> 700L
                    CaptureAnimationStyle.CALM_FADE -> maxOf(420L, setSlideMs + 140L)
                }
            }

            val snap = _ui.value
            val hashes = history.mapTo(HashSet(history.size)) { it.board.zobristHash }
            val activeEngine = if (snap.studyLabel != null || snap.settings.engineKind == EngineKind.KOTLIN) {
                kotlinEngine
            } else {
                maia3Engine
            }

            val chosen = withContext(Dispatchers.Default) {
                activeEngine.chooseMove(
                    state = snap.board,
                    playedUciMoves = snap.uciHistory,
                    initialFen = snap.initialFen,
                    difficulty = snap.difficulty,
                    positionHistoryHashes = hashes,
                    targetEloOverride = snap.activeAscentRungElo,
                )
            }

            val remaining = minPaceMs - startMark.elapsedNow().inWholeMilliseconds
            if (remaining > 0L) {
                if (skipSignal != null) {
                    withTimeoutOrNull(remaining) { skipSignal.await() }
                } else {
                    delay(remaining)
                }
            }
            if (!isActive) return@launch
            _ui.update { it.copy(isEngineThinking = false) }
            if (chosen != null) {
                commitMove(chosen, animateGlide = true)
            }
        }
    }

    private fun startClockLoop() {
        clockJob?.cancel()
        clockJob = scope.launch {
            var lastTickMark = TimeSource.Monotonic.markNow()
            while (isActive) {
                delay(100L)
                val dt = lastTickMark.elapsedNow().inWholeMilliseconds.coerceIn(0L, 500L)
                lastTickMark = TimeSource.Monotonic.markNow()

                val cur = _ui.value
                val shouldTick = cur.clockPreset.isTimed &&
                    !cur.outcome.isOver &&
                    cur.uciHistory.isNotEmpty() &&
                    cur.pendingPromotion == null &&
                    cur.activeSheet == ActiveSheet.NONE &&
                    cur.ascentCeremony == null

                if (!shouldTick) continue

                val isWhite = cur.board.turn == Side.WHITE
                val nextW = if (isWhite) (cur.whiteTimeMs - dt).coerceAtLeast(0L) else cur.whiteTimeMs
                val nextB = if (!isWhite) (cur.blackTimeMs - dt).coerceAtLeast(0L) else cur.blackTimeMs
                val activeMs = if (isWhite) nextW else nextB

                if (activeMs in 1L..10_000L) {
                    val sec = activeMs / 1000L
                    if (sec != lastLowTimeTickSec) {
                        lastLowTimeTickSec = sec
                        soundEngine.playLowTimeTick(cur.settings.soundEnabled)
                    }
                } else {
                    lastLowTimeTickSec = -1L
                }

                if (nextW == 0L || nextB == 0L) {
                    engineJob?.cancel()
                    val timeoutOutcome = if (nextW == 0L) GameOutcome.BLACK_WINS_TIME else GameOutcome.WHITE_WINS_TIME
                    _ui.update {
                        it.copy(
                            whiteTimeMs = nextW,
                            blackTimeMs = nextB,
                            outcome = timeoutOutcome,
                            isEngineThinking = false,
                            selectedSquare = Squares.NONE,
                            legalMovesFromSelected = emptyList(),
                        )
                    }
                    persistCurrentGame()
                    ascentCoordinator.recordActiveGameOutcome(
                        outcome = timeoutOutcome,
                        humanSide = cur.humanSide,
                        moveCount = (cur.uciHistory.size + 1) / 2,
                        ceremonyDelayMs = 0L,
                        onRunContinues = {
                            scheduleGameEndAnimation(timeoutOutcome, cur.mode, cur.humanSide, delayMs = 0L)
                        },
                    )
                } else {
                    _ui.update { it.copy(whiteTimeMs = nextW, blackTimeMs = nextB) }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Persistence
    // -------------------------------------------------------------------------

    private fun persistCurrentGame() {
        val cur = _ui.value
        val timedOutWinner = when (cur.outcome) {
            GameOutcome.WHITE_WINS_TIME -> Side.WHITE
            GameOutcome.BLACK_WINS_TIME -> Side.BLACK
            else -> null
        }
        val resignedWinner = when (cur.outcome) {
            GameOutcome.WHITE_WINS_RESIGNATION -> Side.WHITE
            GameOutcome.BLACK_WINS_RESIGNATION -> Side.BLACK
            else -> null
        }
        store.saveGame(
            SavedGameSnapshot(
                initialFen = cur.initialFen,
                uciMoves = cur.uciHistory,
                mode = cur.mode,
                humanSide = cur.humanSide,
                difficulty = cur.difficulty,
                clockPreset = cur.clockPreset,
                whiteTimeMs = cur.whiteTimeMs,
                blackTimeMs = cur.blackTimeMs,
                studyLabel = cur.studyLabel,
                timedOutWinner = timedOutWinner,
                resignedWinner = resignedWinner,
                ascentRungElo = cur.activeAscentRungElo,
            ),
        )
    }

    private fun restoreSavedGame(
        saved: SavedGameSnapshot,
        settings: RetiSettings,
        savedAscentRun: AscentRunState?,
        savedAscentRecord: AscentRecord,
        solvedPuzzles: Set<String>,
    ) {
        val startBoard = runCatching { BoardState.fromFen(saved.initialFen) }.getOrDefault(BoardState.INITIAL)
        initialState = startBoard
        lastSidePreference = if (saved.humanSide == Side.BLACK) SidePreference.BLACK else SidePreference.WHITE
        history.clear()
        history.add(
            HistoryNode(
                board = startBoard,
                move = null,
                uci = null,
                san = null,
                whiteTimeMs = saved.clockPreset.initialMs,
                blackTimeMs = saved.clockPreset.initialMs,
            ),
        )

        var current = startBoard
        var lastMove: ChessMove? = null
        val ucis = ArrayList<String>(saved.uciMoves.size)
        val sans = ArrayList<String>(saved.uciMoves.size)

        for (uci in saved.uciMoves) {
            val m = MoveGen.parseUci(current, uci) ?: break
            val san = MoveGen.toSan(current, m)
            current = MoveGen.applyMove(current, m)
            lastMove = m
            ucis.add(uci)
            sans.add(san)
            history.add(
                HistoryNode(
                    board = current,
                    move = m,
                    uci = uci,
                    san = san,
                    whiteTimeMs = saved.whiteTimeMs,
                    blackTimeMs = saved.blackTimeMs,
                ),
            )
        }

        val repCount = history.count { it.board.zobristHash == current.zobristHash }
        val outcome = when {
            saved.timedOutWinner == Side.WHITE -> GameOutcome.WHITE_WINS_TIME
            saved.timedOutWinner == Side.BLACK -> GameOutcome.BLACK_WINS_TIME
            saved.resignedWinner == Side.WHITE -> GameOutcome.WHITE_WINS_RESIGNATION
            saved.resignedWinner == Side.BLACK -> GameOutcome.BLACK_WINS_RESIGNATION
            else -> GameRules.evaluateOutcome(current, repetitionCount = repCount)
        }
        val opening = saved.studyLabel ?: OpeningBook.identify(ucis, startBoard.toFen())?.name

        _ui.value = GameUiState(
            settings = settings,
            initialFen = startBoard.toFen(),
            board = current,
            mode = saved.mode,
            humanSide = saved.humanSide,
            difficulty = saved.difficulty,
            clockPreset = saved.clockPreset,
            whiteTimeMs = saved.whiteTimeMs,
            blackTimeMs = saved.blackTimeMs,
            outcome = outcome,
            lastMove = lastMove,
            uciHistory = ucis,
            sanHistory = sans,
            openingWhisper = opening,
            studyLabel = saved.studyLabel,
            material = GameRules.materialBalance(current, initialState),
            ascentRun = savedAscentRun,
            ascentRecord = savedAscentRecord,
            activeAscentRungElo = saved.ascentRungElo?.takeIf { savedAscentRun != null },
            solvedPuzzleIds = solvedPuzzles,
        )

        recomputeCurrentCommentary()
        if (_ui.value.isAscentGame && !outcome.isOver) {
            for (i in 1 until history.size) {
                val beforeBoard = history[i - 1].board
                val move = history[i].move ?: continue
                if (beforeBoard.turn == saved.humanSide) {
                    ascentCoordinator.recordHumanMoveForQuality(beforeBoard, move)
                }
            }
        }
        if (!outcome.isOver) {
            maybeTriggerEngineMove()
        }
    }
}
