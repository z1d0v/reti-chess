package com.reti.app.ui

import androidx.compose.runtime.Immutable
import com.reti.app.chess.BoardState
import com.reti.app.chess.ChessMove
import com.reti.app.chess.ChessPuzzle
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.GameMode
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.MaterialBalance
import com.reti.app.chess.MoveGen
import com.reti.app.chess.Piece
import com.reti.app.chess.Side
import com.reti.app.chess.Squares
import com.reti.app.chess.TournamentEngine
import com.reti.app.chess.TournamentMatch
import com.reti.app.chess.TournamentState
import com.reti.app.data.RetiSettings
import com.reti.app.theme.ChessSetId

/** Metadata describing the most recent move for glide, castling, capture fade, Fable scuffle, or Ronin duel. */
@Immutable
data class MoveAnimEvent(
    val id: Long,
    val move: ChessMove,
    val movedPiece: Piece,
    val capturedPiece: Piece?,
    val animateGlide: Boolean = true,
)

/** Inline pawn-promotion picker anchored over the destination file. */
@Immutable
data class PendingPromotion(
    val from: Int,
    val to: Int,
    val side: Side,
)

/** Active modal sheet presented over the board. */
enum class ActiveSheet {
    NONE,
    PLAY_HUB,
    TOURNAMENT,
    SETTINGS,
}

/** Optional strategic & tactical coaching suggestion shown in casual vs-Computer play. */
@Immutable
data class CoachingHint(
    val from: Int,
    val to: Int,
    val san: String,
    val explanation: String,
)

/** Placement tier for the themed 4.4-second tournament finale animation. */
enum class CeremonyTier {
    FIRST,
    SECOND,
    THIRD,
    LAST,
}

/** Visual tone for the themed end-of-game & cinematic checkmate animation. */
enum class GameEndKind {
    VICTORY,
    DEFEAT,
    DRAW,
}

/** Immutable payload driving [com.reti.app.ui.components.GameEndOverlay]. */
@Immutable
data class GameEndAnimation(
    val kind: GameEndKind,
    val winnerSide: Side?,
    val title: String,
    val subtitle: String,
    val setId: ChessSetId,
    val nonce: Long,
    val isCheckmate: Boolean = false,
)

/** Immutable payload driving [com.reti.app.ui.components.TournamentCeremonyOverlay]. */
@Immutable
data class TournamentCeremony(
    val tier: CeremonyTier,
    val playerName: String,
    val rank: Int,
    val totalPlayers: Int,
    val pointsLabel: String,
    val recordLabel: String,
    val setId: ChessSetId,
    val nonce: Long,
)

/** Complete, single-source-of-truth Compose UI state for Reti. */
@Immutable
data class GameUiState(
    val settings: RetiSettings = RetiSettings(),
    val initialFen: String = BoardState.INITIAL_FEN,
    val board: BoardState = BoardState.INITIAL,
    val mode: GameMode = GameMode.VS_COMPUTER,
    val humanSide: Side = Side.WHITE,
    val difficulty: Difficulty = Difficulty.CASUAL,
    val clockPreset: ClockPreset = ClockPreset.UNTIMED,
    val whiteTimeMs: Long = 0L,
    val blackTimeMs: Long = 0L,
    val outcome: GameOutcome = GameOutcome.IN_PROGRESS,
    val selectedSquare: Int = Squares.NONE,
    val legalMovesFromSelected: List<ChessMove> = emptyList(),
    val lastMove: ChessMove? = null,
    val moveAnim: MoveAnimEvent? = null,
    val pendingPromotion: PendingPromotion? = null,
    val isEngineThinking: Boolean = false,
    val uciHistory: List<String> = emptyList(),
    val sanHistory: List<String> = emptyList(),
    val openingWhisper: String? = null,
    val moveComment: String? = null,
    val moveCommentTag: String? = null,
    val previousMoveComment: String? = null,
    val previousMoveCommentTag: String? = null,
    val viewingPreviousComment: Boolean = false,
    val coachingHint: CoachingHint? = null,
    val isHintThinking: Boolean = false,
    val studyLabel: String? = null,
    val material: MaterialBalance = MaterialBalance(emptyList(), emptyList(), 0),
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val tournament: TournamentState? = null,
    val activeTournamentMatchId: String? = null,
    val tournamentCeremony: TournamentCeremony? = null,
    val gameEndAnimation: GameEndAnimation? = null,
    val activePuzzle: ChessPuzzle? = null,
    val puzzleStepIndex: Int = 0,
    val puzzleSolved: Boolean = false,
    val puzzleHintSquare: Int = Squares.NONE,
    val solvedPuzzleIds: Set<String> = emptySet(),
) {
    val activeTournamentMatch: TournamentMatch?
        get() = activeTournamentMatchId?.let { id -> tournament?.matches?.firstOrNull { it.id == id } }

    val isTournamentMatch: Boolean
        get() = activeTournamentMatch != null

    val isPuzzleMode: Boolean
        get() = activePuzzle != null

    val canSwipeToPreviousComment: Boolean
        get() = !previousMoveComment.isNullOrBlank() && !moveComment.isNullOrBlank() && coachingHint == null

    /**
     * Effective board orientation:
     * - Puzzle: solver's side at bottom.
     * - Tabletop: always White at bottom (Black's pieces & top clock rotate 180°).
     * - Pass & play: automatically flips to the side whose turn it is.
     * - vs Computer: human's side at bottom.
     */
    val boardOrientation: Side
        get() = when {
            activePuzzle != null -> activePuzzle.playerSide
            mode == GameMode.TABLETOP -> Side.WHITE
            mode == GameMode.PASS_AND_PLAY -> board.turn
            else -> humanSide
        }

    val checkedKingSquare: Int
        get() = if (MoveGen.isInCheck(board, board.turn)) board.findKing(board.turn) else Squares.NONE

    val isHumanTurn: Boolean
        get() = !outcome.isOver && !isEngineThinking && when {
            activePuzzle != null -> !puzzleSolved && board.turn == activePuzzle.playerSide
            mode == GameMode.VS_COMPUTER -> board.turn == humanSide
            else -> true
        }

    /** Undo is strictly disallowed in player-to-player modes, tournament matches, and puzzles. */
    val allowsUndo: Boolean
        get() = mode.allowsUndo && !isTournamentMatch && !isPuzzleMode

    val canUndo: Boolean
        get() = allowsUndo && uciHistory.isNotEmpty() && pendingPromotion == null && !isEngineThinking

    /** Strategic Coaching Hints are opt-in in Settings and strictly limited to casual vs-Computer play. */
    val allowsCoachingHint: Boolean
        get() = settings.coachingHints && mode == GameMode.VS_COMPUTER && !isTournamentMatch && !isPuzzleMode

    val canRequestCoachingHint: Boolean
        get() = allowsCoachingHint && isHumanTurn && pendingPromotion == null && !isHintThinking

    /** Resignation is available in any live non-puzzle game (via long-pressing your King or `+ Play`). */
    val canResign: Boolean
        get() = !outcome.isOver && !isPuzzleMode && pendingPromotion == null

    /** The side that concedes if resignation is confirmed right now. */
    val resigningSide: Side
        get() = if (mode == GameMode.VS_COMPUTER) humanSide else board.turn
}

/**
 * Determines whether a finished tournament earns a themed finale ceremony for a human participant:
 * - Any human finishing 1st, 2nd, or 3rd (out of 4+ players; 1st/2nd in a 3-player field) earns a podium ceremony.
 * - Finishing dead last earns the cheeky classic retro-console Last-Place ending.
 */
fun resolveTournamentCeremony(
    tournament: TournamentState,
    setId: ChessSetId,
    nonce: Long,
): TournamentCeremony? {
    if (!tournament.isFinished) return null
    val standings = TournamentEngine.computeStandings(tournament)
    if (standings.isEmpty()) return null
    val total = standings.size

    // Focus on human participants (celebrate the highest-placing human, or trigger Last if finishing bottom!)
    val humanRows = standings.withIndex().filter { it.value.player.isHuman }
    val targetIndexed = humanRows.firstOrNull() ?: return null
    val position = targetIndexed.index + 1 // 1-based unique slot in final standings
    val row = targetIndexed.value

    val tier = when {
        position == 1 -> CeremonyTier.FIRST
        position == total -> CeremonyTier.LAST
        position == 2 -> CeremonyTier.SECOND
        position == 3 -> CeremonyTier.THIRD
        else -> return null
    }

    return TournamentCeremony(
        tier = tier,
        playerName = row.player.name,
        rank = position,
        totalPlayers = total,
        pointsLabel = "${row.formattedPoints()} pts",
        recordLabel = "${row.wins}W · ${row.draws}D · ${row.losses}L",
        setId = setId,
        nonce = nonce,
    )
}

/** Resolves the theme-specific end-of-game animation tone from a terminal [GameOutcome]. */
fun resolveGameEndAnimation(
    outcome: GameOutcome,
    mode: GameMode,
    humanSide: Side,
    setId: ChessSetId,
    nonce: Long,
): GameEndAnimation? {
    if (!outcome.isOver) return null
    val winnerSide = when (outcome) {
        GameOutcome.WHITE_WINS_CHECKMATE,
        GameOutcome.WHITE_WINS_TIME,
        GameOutcome.WHITE_WINS_RESIGNATION -> Side.WHITE
        GameOutcome.BLACK_WINS_CHECKMATE,
        GameOutcome.BLACK_WINS_TIME,
        GameOutcome.BLACK_WINS_RESIGNATION -> Side.BLACK
        else -> null
    }
    val kind = when {
        winnerSide == null -> GameEndKind.DRAW
        mode == GameMode.VS_COMPUTER && winnerSide != humanSide -> GameEndKind.DEFEAT
        else -> GameEndKind.VICTORY
    }
    val isCheckmate = outcome == GameOutcome.WHITE_WINS_CHECKMATE || outcome == GameOutcome.BLACK_WINS_CHECKMATE
    return GameEndAnimation(
        kind = kind,
        winnerSide = winnerSide,
        title = outcome.title(),
        subtitle = outcome.subtitle(),
        setId = setId,
        nonce = nonce,
        isCheckmate = isCheckmate,
    )
}
