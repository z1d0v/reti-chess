package com.reti.app.chess

/** Terminal and in-progress game outcomes. */
enum class GameOutcome(val pgnResult: String, val isOver: Boolean) {
    IN_PROGRESS("*", false),
    WHITE_WINS_CHECKMATE("1-0", true),
    BLACK_WINS_CHECKMATE("0-1", true),
    WHITE_WINS_TIME("1-0", true),
    BLACK_WINS_TIME("0-1", true),
    WHITE_WINS_RESIGNATION("1-0", true),
    BLACK_WINS_RESIGNATION("0-1", true),
    DRAW_STALEMATE("1/2-1/2", true),
    DRAW_REPETITION("1/2-1/2", true),
    DRAW_FIFTY_MOVE("1/2-1/2", true),
    DRAW_INSUFFICIENT_MATERIAL("1/2-1/2", true),
    DRAW_AGREEMENT("1/2-1/2", true);

    fun title(): String = when (this) {
        IN_PROGRESS -> ""
        WHITE_WINS_CHECKMATE,
        WHITE_WINS_TIME,
        WHITE_WINS_RESIGNATION -> "White wins"
        BLACK_WINS_CHECKMATE,
        BLACK_WINS_TIME,
        BLACK_WINS_RESIGNATION -> "Black wins"
        DRAW_STALEMATE,
        DRAW_REPETITION,
        DRAW_FIFTY_MOVE,
        DRAW_INSUFFICIENT_MATERIAL,
        DRAW_AGREEMENT -> "Draw"
    }

    fun subtitle(): String = when (this) {
        IN_PROGRESS -> ""
        WHITE_WINS_CHECKMATE, BLACK_WINS_CHECKMATE -> "By checkmate"
        WHITE_WINS_TIME, BLACK_WINS_TIME -> "On time"
        WHITE_WINS_RESIGNATION, BLACK_WINS_RESIGNATION -> "By resignation"
        DRAW_STALEMATE -> "By stalemate"
        DRAW_REPETITION -> "By threefold repetition"
        DRAW_FIFTY_MOVE -> "By fifty-move rule"
        DRAW_INSUFFICIENT_MATERIAL -> "Insufficient material"
        DRAW_AGREEMENT -> "By agreement"
    }
}

/** Captured piece silhouettes and net material advantage for each side. */
data class MaterialBalance(
    /** Pieces captured BY White (i.e. missing Black pieces), sorted Q, R, B, N, P. */
    val capturedByWhite: List<PieceType>,
    /** Pieces captured BY Black (i.e. missing White pieces), sorted Q, R, B, N, P. */
    val capturedByBlack: List<PieceType>,
    /** Positive when White is ahead, negative when Black is ahead. */
    val whiteAdvantage: Int,
) {
    val whiteLead: Int get() = whiteAdvantage.coerceAtLeast(0)
    val blackLead: Int get() = (-whiteAdvantage).coerceAtLeast(0)
}

object GameRules {

    /** Evaluates FIDE terminal rules (checkmate, stalemate, 3-fold, 50-move, insufficient material). */
    fun evaluateOutcome(
        state: BoardState,
        repetitionCount: Int = 1,
        legalMoves: List<ChessMove> = MoveGen.legalMoves(state),
    ): GameOutcome {
        if (legalMoves.isEmpty()) {
            return if (MoveGen.isInCheck(state, state.turn)) {
                if (state.turn == Side.WHITE) GameOutcome.BLACK_WINS_CHECKMATE else GameOutcome.WHITE_WINS_CHECKMATE
            } else {
                GameOutcome.DRAW_STALEMATE
            }
        }
        if (repetitionCount >= 3) return GameOutcome.DRAW_REPETITION
        if (state.halfMoveClock >= 100) return GameOutcome.DRAW_FIFTY_MOVE
        if (isInsufficientMaterial(state)) return GameOutcome.DRAW_INSUFFICIENT_MATERIAL
        return GameOutcome.IN_PROGRESS
    }

    /** Detects strict FIDE dead-position insufficient mating material (K vs K, K+N vs K, K+B vs K, K+B vs K+B same color). */
    fun isInsufficientMaterial(state: BoardState): Boolean {
        var whiteMinors = 0
        var blackMinors = 0
        var whiteBishopSquareColor = -1
        var blackBishopSquareColor = -1

        for (sq in 0..63) {
            val code = state.rawAt(sq)
            if (code == PIECE_EMPTY) continue
            val side = pieceSide(code) ?: continue
            val type = pieceType(code) ?: continue
            when (type) {
                PieceType.PAWN, PieceType.ROOK, PieceType.QUEEN -> return false
                PieceType.KING -> Unit
                PieceType.KNIGHT -> {
                    if (side == Side.WHITE) whiteMinors++ else blackMinors++
                }
                PieceType.BISHOP -> {
                    val color = (Squares.fileOf(sq) + Squares.rankOf(sq)) and 1
                    if (side == Side.WHITE) {
                        whiteMinors++
                        whiteBishopSquareColor = color
                    } else {
                        blackMinors++
                        blackBishopSquareColor = color
                    }
                }
            }
        }

        val totalMinors = whiteMinors + blackMinors
        if (totalMinors <= 1) return true
        // K+B vs K+B on same-colored squares
        if (whiteMinors == 1 && blackMinors == 1 &&
            whiteBishopSquareColor != -1 && blackBishopSquareColor != -1 &&
            whiteBishopSquareColor == blackBishopSquareColor
        ) {
            return true
        }
        return false
    }

    /**
     * Computes captured pieces and net score difference from a position.
     * Works gracefully even on custom positions (like the 1921 Réti Study) by computing
     * captured icons relative to [initialState].
     */
    fun materialBalance(
        state: BoardState,
        initialState: BoardState = BoardState.INITIAL,
    ): MaterialBalance {
        val initW = IntArray(7)
        val initB = IntArray(7)
        val curW = IntArray(7)
        val curB = IntArray(7)

        for (sq in 0..63) {
            initialState.pieceAt(sq)?.let { p ->
                if (p.side == Side.WHITE) initW[p.type.code]++ else initB[p.type.code]++
            }
            state.pieceAt(sq)?.let { p ->
                if (p.side == Side.WHITE) curW[p.type.code]++ else curB[p.type.code]++
            }
        }

        val order = listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT, PieceType.PAWN)
        val capByWhite = ArrayList<PieceType>()
        val capByBlack = ArrayList<PieceType>()
        for (t in order) {
            val missingBlack = (initB[t.code] - curB[t.code]).coerceAtLeast(0)
            repeat(missingBlack) { capByWhite.add(t) }
            val missingWhite = (initW[t.code] - curW[t.code]).coerceAtLeast(0)
            repeat(missingWhite) { capByBlack.add(t) }
        }

        var whiteScore = 0
        var blackScore = 0
        for (t in order) {
            whiteScore += curW[t.code] * t.value
            blackScore += curB[t.code] * t.value
        }

        return MaterialBalance(
            capturedByWhite = capByWhite,
            capturedByBlack = capByBlack,
            whiteAdvantage = whiteScore - blackScore,
        )
    }

    /** Formats a clean, portable PGN record for one-tap sharing. */
    fun exportPgn(
        initialFen: String,
        sanMoves: List<String>,
        outcome: GameOutcome,
        whiteName: String = "White",
        blackName: String = "Black",
        event: String = "Reti Casual Game",
        openingName: String? = null,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("[Event \"$event\"]")
        sb.appendLine("[Site \"Reti\"]")
        sb.appendLine("[White \"$whiteName\"]")
        sb.appendLine("[Black \"$blackName\"]")
        sb.appendLine("[Result \"${outcome.pgnResult}\"]")
        if (!openingName.isNullOrBlank()) {
            sb.appendLine("[Opening \"$openingName\"]")
        }
        if (initialFen != BoardState.INITIAL_FEN) {
            sb.appendLine("[SetUp \"1\"]")
            sb.appendLine("[FEN \"$initialFen\"]")
        }
        sb.appendLine()

        val tokens = ArrayList<String>(sanMoves.size + 1)
        var moveNum = 1
        var i = 0
        while (i < sanMoves.size) {
            val whiteSan = sanMoves[i]
            val blackSan = sanMoves.getOrNull(i + 1)
            if (blackSan != null) {
                tokens.add("$moveNum. $whiteSan $blackSan")
            } else {
                tokens.add("$moveNum. $whiteSan")
            }
            moveNum++
            i += 2
        }
        tokens.add(outcome.pgnResult)
        sb.append(tokens.joinToString(" "))
        return sb.toString()
    }
}
