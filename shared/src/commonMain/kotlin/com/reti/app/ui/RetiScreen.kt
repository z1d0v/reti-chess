package com.reti.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.PieceType
import com.reti.app.chess.PuzzleTier
import com.reti.app.chess.Side
import com.reti.app.data.SidePreference
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.RetiSet
import com.reti.app.theme.RetiType
import com.reti.app.ui.board.ChessBoard
import com.reti.app.ui.components.AscentCeremonyOverlay
import com.reti.app.ui.components.GameEndOverlay
import com.reti.app.ui.components.GameOverBanner
import com.reti.app.ui.components.MoveCommentaryZone
import com.reti.app.ui.components.PlayerStrip
import com.reti.app.ui.components.PuzzleSolvedBanner
import com.reti.app.ui.components.RetiFooterBar
import com.reti.app.ui.components.resolvePlayerLabel
import com.reti.app.ui.sheets.AscentSheet
import com.reti.app.ui.sheets.PlayHubSheet
import com.reti.app.ui.sheets.RetiIcons
import com.reti.app.ui.sheets.RetiMarkIcon
import com.reti.app.ui.sheets.SettingsSheet

/**
 * Primary Reti board-first screen scaffold:
 * Top header → Optical-center ChessBoard → Centered balanced Commentary/Hint space →
 * Contextual Zen footer bar → Modal sheets, 2.8s Game-End & 4.4s Ascent Finale overlays.
 */
@Composable
fun RetiScreen(
    ui: GameUiState,
    appVersion: String,
    onSquareTap: (Int) -> Unit,
    onPiecePickup: (Int) -> Unit,
    onDragMove: (Int, Int) -> Unit,
    onPromotionSelect: (PieceType) -> Unit,
    onPromotionDismiss: () -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit,
    onCloseSheet: () -> Unit,
    onStartGame: (GameMode, SidePreference, Difficulty, ClockPreset) -> Unit,
    onSelectSet: (ChessSetId) -> Unit,
    onSelectEngine: (EngineKind) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onTableAnimationsChange: (Boolean) -> Unit,
    onCoordsChange: (Boolean) -> Unit,
    onHintsChange: (Boolean) -> Unit,
    onCommentaryChange: (Boolean) -> Unit,
    onCoachingHintsChange: (Boolean) -> Unit,
    onToggleZen: () -> Unit,
    onMatchIconChange: (Boolean) -> Unit,
    onUndo: () -> Unit,
    onKingLongPressFeedback: () -> Unit,
    onResignGame: () -> Unit,
    onQuickPlay: () -> Unit,
    onRematch: () -> Unit,
    onPlayRetiStudy: () -> Unit,
    onStartAscent: (Int, ClockPreset) -> Unit,
    onNextAscentRung: () -> Unit,
    onReplayAscent: () -> Unit,
    onEndAscent: () -> Unit,
    onReplayCeremony: () -> Unit,
    onDismissCeremony: () -> Unit,
    onDismissGameEnd: () -> Unit,
    onStartPuzzle: (String) -> Unit,
    onStartNextPuzzle: (PuzzleTier?) -> Unit,
    onPuzzleHint: () -> Unit,
    onRetryPuzzle: () -> Unit,
    onCoachingHint: () -> Unit,
    onShowPreviousComment: () -> Unit,
    onShowCurrentComment: () -> Unit,
    onToggleCommentView: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current
    val zen = ui.settings.zenMode
    val tabletop = ui.mode == GameMode.TABLETOP && !ui.isPuzzleMode

    val bottomSide = ui.boardOrientation
    val topSide = bottomSide.opposite()
    var showEndAscentConfirm by remember { mutableStateOf(false) }
    var showResignConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(set.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(visible = !zen, enter = fadeIn(), exit = fadeOut()) {
                RetiHeader(ui = ui, onToggleZen = onToggleZen)
            }

            Spacer(Modifier.weight(if (zen) 0.42f else 0.26f))

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!zen || ui.clockPreset.isTimed) {
                    PlayerStrip(
                        side = topSide,
                        label = resolvePlayerLabel(ui, topSide),
                        isActiveTurn = !ui.outcome.isOver && !ui.puzzleSolved && ui.board.turn == topSide,
                        isThinking = ui.isEngineThinking && ui.board.turn == topSide,
                        captured = if (topSide == Side.WHITE) ui.material.capturedByWhite else ui.material.capturedByBlack,
                        leadPoints = if (topSide == Side.WHITE) ui.material.whiteLead else ui.material.blackLead,
                        clockMs = if (ui.clockPreset.isTimed) {
                            if (topSide == Side.WHITE) ui.whiteTimeMs else ui.blackTimeMs
                        } else null,
                        showMetadata = !zen,
                        rotate180 = tabletop,
                        set = set,
                    )
                    Spacer(Modifier.height(6.dp))
                }

                ChessBoard(
                    state = ui.board,
                    chessSet = set,
                    orientation = ui.boardOrientation,
                    tabletopMode = tabletop,
                    selectedSquare = ui.selectedSquare,
                    legalMovesFromSelected = ui.legalMovesFromSelected,
                    lastMove = ui.lastMove,
                    checkedKingSquare = ui.checkedKingSquare,
                    hintSquare = ui.puzzleHintSquare,
                    hintArrow = ui.coachingHint?.let { it.from to it.to },
                    showCoordinates = ui.settings.showCoordinates,
                    showLegalHints = ui.settings.showLegalHints,
                    tableAnimations = ui.settings.tableAnimations,
                    pendingPromotion = ui.pendingPromotion,
                    moveAnim = ui.moveAnim,
                    interactive = ui.isHumanTurn,
                    onSquareTap = onSquareTap,
                    onPiecePickup = onPiecePickup,
                    onMoveAttempt = onDragMove,
                    onPromotionSelect = onPromotionSelect,
                    onPromotionDismiss = onPromotionDismiss,
                    onKingLongPress = if (ui.canResign) {
                        {
                            onKingLongPressFeedback()
                            showResignConfirm = true
                        }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (zen) 4.dp else 8.dp),
                )

                if (!zen || ui.clockPreset.isTimed) {
                    Spacer(Modifier.height(6.dp))
                    PlayerStrip(
                        side = bottomSide,
                        label = resolvePlayerLabel(ui, bottomSide),
                        isActiveTurn = !ui.outcome.isOver && !ui.puzzleSolved && ui.board.turn == bottomSide,
                        isThinking = ui.isEngineThinking && ui.board.turn == bottomSide,
                        captured = if (bottomSide == Side.WHITE) ui.material.capturedByWhite else ui.material.capturedByBlack,
                        leadPoints = if (bottomSide == Side.WHITE) ui.material.whiteLead else ui.material.blackLead,
                        clockMs = if (ui.clockPreset.isTimed) {
                            if (bottomSide == Side.WHITE) ui.whiteTimeMs else ui.blackTimeMs
                        } else null,
                        showMetadata = !zen,
                        rotate180 = false,
                        set = set,
                    )
                }
            }

            // Centered free space below board: Coaching Hint, Move Commentary, Puzzle Solved, or Game Over
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    ui.isPuzzleMode && ui.puzzleSolved && ui.activePuzzle != null -> {
                        PuzzleSolvedBanner(
                            title = ui.activePuzzle.title,
                            note = ui.activePuzzle.solvedNote,
                            onNextPuzzle = { onStartNextPuzzle(null) },
                            onRetry = onRetryPuzzle,
                        )
                    }

                    ui.outcome.isOver && !ui.isPuzzleMode -> {
                        val runFinished = ui.ascentRun?.isFinished == true
                        val nextElo = ui.ascentRun?.currentRungElo
                        GameOverBanner(
                            title = ui.outcome.title(),
                            subtitle = ui.outcome.subtitle(),
                            finalNote = if (ui.settings.moveCommentary) ui.moveComment else null,
                            primaryLabel = when {
                                ui.isAscentGame && runFinished -> "Run summary"
                                ui.isAscentGame && nextElo != null -> "Climb · $nextElo"
                                else -> "Rematch"
                            },
                            onPrimaryAction = if (ui.isAscentGame) onNextAscentRung else onRematch,
                        )
                    }

                    ui.isHintThinking -> {
                        Text(
                            text = "Evaluating tactical & strategic ideas…",
                            style = type.monoAccent,
                            textAlign = TextAlign.Center,
                        )
                    }

                    ui.coachingHint != null -> {
                        MoveCommentaryZone(
                            comment = ui.coachingHint.explanation,
                            tag = "Coach · ${ui.coachingHint.san}",
                            viewingPrevious = false,
                            canSwipeToPrevious = false,
                            showAccentHeader = true,
                            onShowPrevious = {},
                            onShowCurrent = {},
                            onToggleView = {},
                        )
                    }

                    (ui.settings.moveCommentary || ui.isPuzzleMode) && !ui.moveComment.isNullOrBlank() -> {
                        val showingPrev = ui.viewingPreviousComment && !ui.previousMoveComment.isNullOrBlank()
                        val displayComment = if (showingPrev) ui.previousMoveComment!! else ui.moveComment!!
                        val displayTag = if (showingPrev) ui.previousMoveCommentTag else ui.moveCommentTag
                        val otherComment = if (showingPrev) ui.moveComment else ui.previousMoveComment
                        val otherTag = if (showingPrev) ui.moveCommentTag else ui.previousMoveCommentTag
                        MoveCommentaryZone(
                            comment = displayComment,
                            tag = displayTag,
                            viewingPrevious = showingPrev,
                            canSwipeToPrevious = ui.canSwipeToPreviousComment,
                            showAccentHeader = ui.isPuzzleMode,
                            onShowPrevious = onShowPreviousComment,
                            onShowCurrent = onShowCurrentComment,
                            onToggleView = onToggleCommentView,
                            alternateComment = otherComment,
                            alternateTag = otherTag,
                        )
                    }

                    !zen && !ui.openingWhisper.isNullOrBlank() -> {
                        Text(
                            text = ui.openingWhisper,
                            style = type.mono,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 24.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !zen, enter = fadeIn(), exit = fadeOut()) {
                val activeRun = ui.ascentRun
                RetiFooterBar(
                    showAscentTab = activeRun != null,
                    ascentTabLabel = if (activeRun != null && !activeRun.isFinished) "${activeRun.currentRungElo}" else "Ascent",
                    hasLiveAscent = activeRun != null && !activeRun.isFinished,
                    isPuzzleMode = ui.isPuzzleMode,
                    canPuzzleHint = ui.isPuzzleMode && !ui.puzzleSolved && !ui.isEngineThinking,
                    showCoachingHint = ui.allowsCoachingHint,
                    canCoachingHint = ui.canRequestCoachingHint,
                    coachingHintActive = ui.coachingHint != null,
                    showUndo = ui.allowsUndo,
                    canUndo = ui.canUndo,
                    onOpenPlayHub = { onOpenSheet(ActiveSheet.PLAY_HUB) },
                    onQuickPlay = onQuickPlay,
                    onAscent = { onOpenSheet(ActiveSheet.ASCENT) },
                    onAscentLongPress = { showEndAscentConfirm = true },
                    onPuzzleHint = onPuzzleHint,
                    onNextPuzzle = { onStartNextPuzzle(null) },
                    onCoachingHint = onCoachingHint,
                    onUndo = onUndo,
                    onSettings = { onOpenSheet(ActiveSheet.SETTINGS) },
                )
            }
        }

        if (zen) {
            IconButton(
                onClick = onToggleZen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .alpha(0.55f),
            ) {
                Icon(
                    imageVector = RetiIcons.ZenExit,
                    contentDescription = "Exit Zen mode",
                    tint = set.muted,
                )
            }
        }
    }

    when (ui.activeSheet) {
        ActiveSheet.NONE -> Unit
        ActiveSheet.PLAY_HUB -> PlayHubSheet(
            currentMode = ui.mode,
            isPuzzleMode = ui.isPuzzleMode,
            currentDifficulty = ui.difficulty,
            currentClock = ui.clockPreset,
            activeEngine = ui.settings.engineKind,
            hasActiveAscent = ui.ascentRun != null && !ui.ascentRun.isFinished,
            activeAscentRungElo = ui.ascentRun?.takeIf { !it.isFinished }?.currentRungElo,
            ascentRecord = ui.ascentRecord,
            canResignCurrentGame = ui.canResign && ui.uciHistory.isNotEmpty(),
            solvedPuzzleIds = ui.solvedPuzzleIds,
            activePuzzleId = ui.activePuzzle?.id,
            onStartGame = onStartGame,
            onRequestResign = {
                onCloseSheet()
                showResignConfirm = true
            },
            onOpenAscent = { onOpenSheet(ActiveSheet.ASCENT) },
            onStartPuzzle = onStartPuzzle,
            onStartNextPuzzle = onStartNextPuzzle,
            onDismiss = onCloseSheet,
        )
        ActiveSheet.ASCENT -> AscentSheet(
            run = ui.ascentRun,
            record = ui.ascentRecord,
            isActiveBoardAscent = ui.isAscentGame,
            isBoardGameOver = ui.outcome.isOver,
            activeEngine = ui.settings.engineKind,
            canWatchFinale = ui.ascentRun?.isFinished == true,
            onStartAscent = onStartAscent,
            onPlayNextRung = onNextAscentRung,
            onReplaySameSetup = onReplayAscent,
            onEndRun = onEndAscent,
            onWatchFinale = onReplayCeremony,
            onDismiss = onCloseSheet,
        )
        ActiveSheet.SETTINGS -> SettingsSheet(
            settings = ui.settings,
            appVersion = appVersion,
            ascentRecord = ui.ascentRecord,
            onSelectSet = onSelectSet,
            onSelectEngine = onSelectEngine,
            onSoundChange = onSoundChange,
            onHapticsChange = onHapticsChange,
            onTableAnimationsChange = onTableAnimationsChange,
            onCoordsChange = onCoordsChange,
            onHintsChange = onHintsChange,
            onCommentaryChange = onCommentaryChange,
            onCoachingHintsChange = onCoachingHintsChange,
            onToggleZen = onToggleZen,
            onMatchIconChange = onMatchIconChange,
            onPlayRetiStudy = onPlayRetiStudy,
            onDismiss = onCloseSheet,
        )
    }

    // 2.8s Translucent Themed End-of-Game Animation (Victory / Defeat / Draw per table)
    if (ui.ascentCeremony == null) {
        ui.gameEndAnimation?.let { anim ->
            GameEndOverlay(
                anim = anim,
                onDismiss = onDismissGameEnd,
            )
        }
    }

    // 4.4s Full-Screen Themed Ascent Finale Ceremony (New Record, Milestone, or Early Fall)
    ui.ascentCeremony?.let { ceremony ->
        AscentCeremonyOverlay(
            ceremony = ceremony,
            onDismiss = onDismissCeremony,
        )
    }

    // Long-press Ascent tab confirmation to end the active climb safely
    if (showEndAscentConfirm && ui.ascentRun != null) {
        AlertDialog(
            onDismissRequest = { showEndAscentConfirm = false },
            containerColor = set.surface,
            titleContentColor = set.ink,
            textContentColor = set.muted,
            title = { Text(text = "End Ascent run?", style = type.rowTitle) },
            text = {
                Text(
                    text = "This clears the current climb. Your all-time Personal Best and badge stay saved.",
                    style = type.rowSub,
                )
            },
            dismissButton = {
                TextButton(onClick = { showEndAscentConfirm = false }) {
                    Text(text = "Keep climbing", style = type.pill.copy(color = set.muted))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showEndAscentConfirm = false
                        onEndAscent()
                    },
                ) {
                    Text(text = "End run", style = type.pill.copy(color = set.danger))
                }
            },
        )
    }

    // Long-press King (or + Play backup) confirmation to tip the King and resign safely
    if (showResignConfirm && ui.canResign) {
        val promptBody = when {
            ui.isAscentGame ->
                "Tip your King to resign this rung? One loss ends your Ascent run."
            ui.mode == GameMode.VS_COMPUTER ->
                "Tip your King to concede this game?"
            else -> {
                val playerLabel = resolvePlayerLabel(ui, ui.resigningSide)
                "$playerLabel tips the King to concede this match?"
            }
        }
        AlertDialog(
            onDismissRequest = { showResignConfirm = false },
            containerColor = set.surface,
            titleContentColor = set.ink,
            textContentColor = set.muted,
            title = { Text(text = "Resign game?", style = type.rowTitle) },
            text = { Text(text = promptBody, style = type.rowSub) },
            dismissButton = {
                TextButton(onClick = { showResignConfirm = false }) {
                    Text(text = "Keep playing", style = type.pill.copy(color = set.muted))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResignConfirm = false
                        onResignGame()
                    },
                ) {
                    Text(text = "Resign", style = type.pill.copy(color = set.danger))
                }
            },
        )
    }
}

@Composable
private fun RetiHeader(
    ui: GameUiState,
    onToggleZen: () -> Unit,
) {
    val set = RetiSet.current
    val type = RetiType.current

    val modeTag = when {
        ui.isPuzzleMode && ui.activePuzzle != null ->
            "Puzzle · ${ui.activePuzzle.theme}"
        ui.activeAscentRungElo != null ->
            "Ascent · ${ui.activeAscentRungElo}"
        ui.mode == GameMode.VS_COMPUTER -> {
            val engineTag = if (ui.studyLabel != null || ui.settings.engineKind == EngineKind.KOTLIN) {
                "Kotlin"
            } else {
                "Maia-3"
            }
            "$engineTag · ${ui.difficulty.label}"
        }
        ui.mode == GameMode.PASS_AND_PLAY -> "Pass & play"
        else -> "Tabletop"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RetiMarkIcon(size = 24.dp)
            Spacer(Modifier.width(7.dp))
            Text(text = "RETI", style = type.brandTitle)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = modeTag, style = type.mono)
            Spacer(Modifier.width(6.dp))
            IconButton(
                onClick = onToggleZen,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = RetiIcons.ZenEnter,
                    contentDescription = "Zen mode",
                    tint = set.muted,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}
