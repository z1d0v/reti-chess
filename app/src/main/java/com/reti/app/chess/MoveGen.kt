package com.reti.app.chess

/** Pure-Kotlin FIDE legal move generator, SAN formatter, and PGN exporter. */
object MoveGen {

    private val KNIGHT_OFFSETS = arrayOf(
        intArrayOf(-2, -1), intArrayOf(-2, 1),
        intArrayOf(-1, -2), intArrayOf(-1, 2),
        intArrayOf(1, -2), intArrayOf(1, 2),
        intArrayOf(2, -1), intArrayOf(2, 1),
    )

    private val KING_OFFSETS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(0, -1), intArrayOf(1, -1),
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(-1, 1), intArrayOf(0, 1), intArrayOf(1, 1),
    )

    private val BISHOP_DIRS = arrayOf(
        intArrayOf(-1, -1), intArrayOf(1, -1),
        intArrayOf(-1, 1), intArrayOf(1, 1),
    )

    private val ROOK_DIRS = arrayOf(
        intArrayOf(-1, 0), intArrayOf(1, 0),
        intArrayOf(0, -1), intArrayOf(0, 1),
    )

    private val QUEEN_DIRS = BISHOP_DIRS + ROOK_DIRS

    /** Returns true if [sq] is attacked by any piece belonging to [bySide]. */
    fun isSquareAttacked(squares: ByteArray, sq: Int, bySide: Side): Boolean {
        val f = Squares.fileOf(sq)
        val r = Squares.rankOf(sq)

        // Pawn attacks: look from target back toward attacking pawn's rank.
        val pawnRank = if (bySide == Side.WHITE) r - 1 else r + 1
        val enemyPawn = if (bySide == Side.WHITE) PIECE_WP else PIECE_BP
        if (pawnRank in 0..7) {
            if (f > 0 && squares[Squares.of(f - 1, pawnRank)] == enemyPawn) return true
            if (f < 7 && squares[Squares.of(f + 1, pawnRank)] == enemyPawn) return true
        }

        // Knight attacks
        val enemyKnight = if (bySide == Side.WHITE) PIECE_WN else PIECE_BN
        for (o in KNIGHT_OFFSETS) {
            val nf = f + o[0]
            val nr = r + o[1]
            if (Squares.isValid(nf, nr) && squares[Squares.of(nf, nr)] == enemyKnight) return true
        }

        // King attacks
        val enemyKing = if (bySide == Side.WHITE) PIECE_WK else PIECE_BK
        for (o in KING_OFFSETS) {
            val kf = f + o[0]
            val kr = r + o[1]
            if (Squares.isValid(kf, kr) && squares[Squares.of(kf, kr)] == enemyKing) return true
        }

        // Diagonal sliders (Bishop / Queen)
        val enemyBishop = if (bySide == Side.WHITE) PIECE_WB else PIECE_BB
        val enemyQueen = if (bySide == Side.WHITE) PIECE_WQ else PIECE_BQ
        for (d in BISHOP_DIRS) {
            var cf = f + d[0]
            var cr = r + d[1]
            while (Squares.isValid(cf, cr)) {
                val p = squares[Squares.of(cf, cr)]
                if (p != PIECE_EMPTY) {
                    if (p == enemyBishop || p == enemyQueen) return true
                    break
                }
                cf += d[0]
                cr += d[1]
            }
        }

        // Orthogonal sliders (Rook / Queen)
        val enemyRook = if (bySide == Side.WHITE) PIECE_WR else PIECE_BR
        for (d in ROOK_DIRS) {
            var cf = f + d[0]
            var cr = r + d[1]
            while (Squares.isValid(cf, cr)) {
                val p = squares[Squares.of(cf, cr)]
                if (p != PIECE_EMPTY) {
                    if (p == enemyRook || p == enemyQueen) return true
                    break
                }
                cf += d[0]
                cr += d[1]
            }
        }

        return false
    }

    fun isInCheck(state: BoardState, side: Side = state.turn): Boolean {
        val kingSq = state.findKing(side)
        if (kingSq == Squares.NONE) return false
        return isSquareAttacked(state.squares, kingSq, side.opposite())
    }

    /** Generates all pseudo-legal moves (used internally before king-safety filter). */
    fun pseudoLegalMoves(state: BoardState, capturesOnly: Boolean = false): ArrayList<ChessMove> {
        val out = ArrayList<ChessMove>(48)
        val side = state.turn
        val opp = side.opposite()
        val sqs = state.squares

        for (sq in 0..63) {
            val code = sqs[sq]
            if (code == PIECE_EMPTY || pieceSide(code) != side) continue
            val type = pieceType(code) ?: continue
            val f = Squares.fileOf(sq)
            val r = Squares.rankOf(sq)

            when (type) {
                PieceType.PAWN -> generatePawnMoves(state, sq, f, r, side, opp, capturesOnly, out)
                PieceType.KNIGHT -> {
                    for (o in KNIGHT_OFFSETS) {
                        val nf = f + o[0]
                        val nr = r + o[1]
                        if (!Squares.isValid(nf, nr)) continue
                        val targetSq = Squares.of(nf, nr)
                        val target = sqs[targetSq]
                        if (target == PIECE_EMPTY) {
                            if (!capturesOnly) out.add(ChessMove(sq, targetSq))
                        } else if (pieceSide(target) == opp) {
                            out.add(ChessMove(sq, targetSq, captured = pieceType(target)))
                        }
                    }
                }
                PieceType.BISHOP -> generateSliderMoves(sqs, sq, f, r, opp, BISHOP_DIRS, capturesOnly, out)
                PieceType.ROOK -> generateSliderMoves(sqs, sq, f, r, opp, ROOK_DIRS, capturesOnly, out)
                PieceType.QUEEN -> generateSliderMoves(sqs, sq, f, r, opp, QUEEN_DIRS, capturesOnly, out)
                PieceType.KING -> {
                    for (o in KING_OFFSETS) {
                        val nf = f + o[0]
                        val nr = r + o[1]
                        if (!Squares.isValid(nf, nr)) continue
                        val targetSq = Squares.of(nf, nr)
                        val target = sqs[targetSq]
                        if (target == PIECE_EMPTY) {
                            if (!capturesOnly) out.add(ChessMove(sq, targetSq))
                        } else if (pieceSide(target) == opp) {
                            out.add(ChessMove(sq, targetSq, captured = pieceType(target)))
                        }
                    }
                    if (!capturesOnly) {
                        generateCastlingMoves(state, sq, side, opp, out)
                    }
                }
            }
        }
        return out
    }

    private fun generatePawnMoves(
        state: BoardState,
        sq: Int,
        f: Int,
        r: Int,
        side: Side,
        opp: Side,
        capturesOnly: Boolean,
        out: ArrayList<ChessMove>,
    ) {
        val sqs = state.squares
        val dir = if (side == Side.WHITE) 1 else -1
        val startRank = if (side == Side.WHITE) 1 else 6
        val promoRank = if (side == Side.WHITE) 7 else 0
        val nextRank = r + dir
        if (nextRank !in 0..7) return

        // Single push (include promotions in capturesOnly for quiescence!)
        val oneSq = Squares.of(f, nextRank)
        if (sqs[oneSq] == PIECE_EMPTY) {
            if (nextRank == promoRank) {
                for (promo in PieceType.PROMOTIONS) {
                    out.add(ChessMove(sq, oneSq, promotion = promo))
                }
            } else if (!capturesOnly) {
                out.add(ChessMove(sq, oneSq))
                if (r == startRank) {
                    val twoSq = Squares.of(f, r + 2 * dir)
                    if (sqs[twoSq] == PIECE_EMPTY) {
                        out.add(ChessMove(sq, twoSq))
                    }
                }
            }
        }

        // Captures + En Passant
        for (df in intArrayOf(-1, 1)) {
            val nf = f + df
            if (nf !in 0..7) continue
            val targetSq = Squares.of(nf, nextRank)
            val target = sqs[targetSq]
            if (target != PIECE_EMPTY && pieceSide(target) == opp) {
                val capType = pieceType(target)
                if (nextRank == promoRank) {
                    for (promo in PieceType.PROMOTIONS) {
                        out.add(ChessMove(sq, targetSq, promotion = promo, captured = capType))
                    }
                } else {
                    out.add(ChessMove(sq, targetSq, captured = capType))
                }
            } else if (targetSq == state.enPassantSquare) {
                out.add(ChessMove(sq, targetSq, captured = PieceType.PAWN, isEnPassant = true))
            }
        }
    }

    private fun generateSliderMoves(
        sqs: ByteArray,
        sq: Int,
        f: Int,
        r: Int,
        opp: Side,
        dirs: Array<IntArray>,
        capturesOnly: Boolean,
        out: ArrayList<ChessMove>,
    ) {
        for (d in dirs) {
            var cf = f + d[0]
            var cr = r + d[1]
            while (Squares.isValid(cf, cr)) {
                val targetSq = Squares.of(cf, cr)
                val target = sqs[targetSq]
                if (target == PIECE_EMPTY) {
                    if (!capturesOnly) out.add(ChessMove(sq, targetSq))
                } else {
                    if (pieceSide(target) == opp) {
                        out.add(ChessMove(sq, targetSq, captured = pieceType(target)))
                    }
                    break
                }
                cf += d[0]
                cr += d[1]
            }
        }
    }

    private fun generateCastlingMoves(
        state: BoardState,
        kingSq: Int,
        side: Side,
        opp: Side,
        out: ArrayList<ChessMove>,
    ) {
        val sqs = state.squares
        if (side == Side.WHITE && kingSq == Squares.E1) {
            if ((state.castlingRights and Castling.WHITE_KING) != 0 &&
                sqs[Squares.F1] == PIECE_EMPTY &&
                sqs[Squares.G1] == PIECE_EMPTY &&
                sqs[Squares.H1] == PIECE_WR &&
                !isSquareAttacked(sqs, Squares.E1, opp) &&
                !isSquareAttacked(sqs, Squares.F1, opp) &&
                !isSquareAttacked(sqs, Squares.G1, opp)
            ) {
                out.add(ChessMove(Squares.E1, Squares.G1, isCastleKingSide = true))
            }
            if ((state.castlingRights and Castling.WHITE_QUEEN) != 0 &&
                sqs[Squares.D1] == PIECE_EMPTY &&
                sqs[Squares.C1] == PIECE_EMPTY &&
                sqs[Squares.B1] == PIECE_EMPTY &&
                sqs[Squares.A1] == PIECE_WR &&
                !isSquareAttacked(sqs, Squares.E1, opp) &&
                !isSquareAttacked(sqs, Squares.D1, opp) &&
                !isSquareAttacked(sqs, Squares.C1, opp)
            ) {
                out.add(ChessMove(Squares.E1, Squares.C1, isCastleQueenSide = true))
            }
        } else if (side == Side.BLACK && kingSq == Squares.E8) {
            if ((state.castlingRights and Castling.BLACK_KING) != 0 &&
                sqs[Squares.F8] == PIECE_EMPTY &&
                sqs[Squares.G8] == PIECE_EMPTY &&
                sqs[Squares.H8] == PIECE_BR &&
                !isSquareAttacked(sqs, Squares.E8, opp) &&
                !isSquareAttacked(sqs, Squares.F8, opp) &&
                !isSquareAttacked(sqs, Squares.G8, opp)
            ) {
                out.add(ChessMove(Squares.E8, Squares.G8, isCastleKingSide = true))
            }
            if ((state.castlingRights and Castling.BLACK_QUEEN) != 0 &&
                sqs[Squares.D8] == PIECE_EMPTY &&
                sqs[Squares.C8] == PIECE_EMPTY &&
                sqs[Squares.B8] == PIECE_EMPTY &&
                sqs[Squares.A8] == PIECE_BR &&
                !isSquareAttacked(sqs, Squares.E8, opp) &&
                !isSquareAttacked(sqs, Squares.D8, opp) &&
                !isSquareAttacked(sqs, Squares.C8, opp)
            ) {
                out.add(ChessMove(Squares.E8, Squares.C8, isCastleQueenSide = true))
            }
        }
    }

    /** Generates all strictly legal moves for [state.turn]. */
    fun legalMoves(state: BoardState, capturesOnly: Boolean = false): List<ChessMove> {
        val pseudo = pseudoLegalMoves(state, capturesOnly)
        val legal = ArrayList<ChessMove>(pseudo.size)
        val mover = state.turn
        val opp = mover.opposite()
        val scratch = state.squares.copyOf()
        val kingCode = if (mover == Side.WHITE) PIECE_WK else PIECE_BK
        val origKingSq = state.findKing(mover)

        for (move in pseudo) {
            val movingPiece = scratch[move.from]
            val capturedCode = scratch[move.to]
            val epCapturedSq = if (move.isEnPassant) {
                Squares.of(Squares.fileOf(move.to), Squares.rankOf(move.from))
            } else {
                Squares.NONE
            }
            val epCapturedCode = if (epCapturedSq != Squares.NONE) scratch[epCapturedSq] else PIECE_EMPTY

            // Make move in scratch
            scratch[move.from] = PIECE_EMPTY
            scratch[move.to] = if (move.promotion != null) {
                encodePiece(mover, move.promotion)
            } else {
                movingPiece
            }
            if (epCapturedSq != Squares.NONE) scratch[epCapturedSq] = PIECE_EMPTY

            val kingSq = if (movingPiece == kingCode) move.to else origKingSq
            val safe = kingSq != Squares.NONE && !isSquareAttacked(scratch, kingSq, opp)

            // Unmake in scratch
            scratch[move.from] = movingPiece
            scratch[move.to] = capturedCode
            if (epCapturedSq != Squares.NONE) scratch[epCapturedSq] = epCapturedCode

            if (safe) legal.add(move)
        }
        return legal
    }

    /** Applies a legal move and returns the next immutable [BoardState]. */
    fun applyMove(state: BoardState, move: ChessMove): BoardState {
        val next = state.copySquares()
        val mover = state.turn
        val movingPiece = next[move.from]
        val movingType = pieceType(movingPiece)
        val wasCapture = next[move.to] != PIECE_EMPTY || move.isEnPassant

        next[move.from] = PIECE_EMPTY
        next[move.to] = if (move.promotion != null) {
            encodePiece(mover, move.promotion)
        } else {
            movingPiece
        }

        if (move.isEnPassant) {
            val epCapSq = Squares.of(Squares.fileOf(move.to), Squares.rankOf(move.from))
            next[epCapSq] = PIECE_EMPTY
        }

        if (move.isCastleKingSide) {
            if (mover == Side.WHITE) {
                next[Squares.H1] = PIECE_EMPTY
                next[Squares.F1] = PIECE_WR
            } else {
                next[Squares.H8] = PIECE_EMPTY
                next[Squares.F8] = PIECE_BR
            }
        } else if (move.isCastleQueenSide) {
            if (mover == Side.WHITE) {
                next[Squares.A1] = PIECE_EMPTY
                next[Squares.D1] = PIECE_WR
            } else {
                next[Squares.A8] = PIECE_EMPTY
                next[Squares.D8] = PIECE_BR
            }
        }

        // Update castling rights whenever kings/rooks move or home rooks are captured.
        var castling = state.castlingRights
        when (move.from) {
            Squares.E1 -> castling = castling and (Castling.WHITE_KING or Castling.WHITE_QUEEN).inv()
            Squares.A1 -> castling = castling and Castling.WHITE_QUEEN.inv()
            Squares.H1 -> castling = castling and Castling.WHITE_KING.inv()
            Squares.E8 -> castling = castling and (Castling.BLACK_KING or Castling.BLACK_QUEEN).inv()
            Squares.A8 -> castling = castling and Castling.BLACK_QUEEN.inv()
            Squares.H8 -> castling = castling and Castling.BLACK_KING.inv()
        }
        when (move.to) {
            Squares.A1 -> castling = castling and Castling.WHITE_QUEEN.inv()
            Squares.H1 -> castling = castling and Castling.WHITE_KING.inv()
            Squares.A8 -> castling = castling and Castling.BLACK_QUEEN.inv()
            Squares.H8 -> castling = castling and Castling.BLACK_KING.inv()
        }

        // En passant square after a double pawn push
        val epSq = if (movingType == PieceType.PAWN && kotlin.math.abs(Squares.rankOf(move.to) - Squares.rankOf(move.from)) == 2) {
            Squares.of(Squares.fileOf(move.from), (Squares.rankOf(move.from) + Squares.rankOf(move.to)) / 2)
        } else {
            Squares.NONE
        }

        val halfMove = if (movingType == PieceType.PAWN || wasCapture) 0 else state.halfMoveClock + 1
        val fullMove = if (mover == Side.BLACK) state.fullMoveNumber + 1 else state.fullMoveNumber

        return BoardState(
            squares = next,
            turn = mover.opposite(),
            castlingRights = castling,
            enPassantSquare = epSq,
            halfMoveClock = halfMove,
            fullMoveNumber = fullMove,
        )
    }

    /** Parses a UCI move string (e.g. "e2e4", "e7e8q") against legal moves in [state]. */
    fun parseUci(state: BoardState, uci: String): ChessMove? {
        val clean = uci.trim().lowercase()
        if (clean.length !in 4..5) return null
        val from = Squares.parse(clean.substring(0, 2))
        val to = Squares.parse(clean.substring(2, 4))
        val promo = if (clean.length == 5) PieceType.fromChar(clean[4]) else null
        return legalMoves(state).firstOrNull {
            it.from == from && it.to == to && it.promotion == promo
        }
    }

    /** Formats a legal [move] played from [state] into Standard Algebraic Notation (SAN). */
    fun toSan(state: BoardState, move: ChessMove, allLegal: List<ChessMove> = legalMoves(state)): String {
        val next = applyMove(state, move)
        val inCheck = isInCheck(next, next.turn)
        val suffix = when {
            inCheck && legalMoves(next).isEmpty() -> "#"
            inCheck -> "+"
            else -> ""
        }

        if (move.isCastleKingSide) return "O-O$suffix"
        if (move.isCastleQueenSide) return "O-O-O$suffix"

        val piece = state.pieceAt(move.from) ?: return move.uci()
        val sb = StringBuilder(8)
        if (piece.type == PieceType.PAWN) {
            if (move.isCapture) {
                sb.append(('a'.code + Squares.fileOf(move.from)).toChar())
                sb.append('x')
            }
            sb.append(Squares.name(move.to))
            if (move.promotion != null) {
                sb.append('=')
                sb.append(move.promotion.symbol)
            }
        } else {
            sb.append(piece.type.symbol)
            // Disambiguate if another same-type friendly piece can legally move to move.to
            val others = allLegal.filter {
                it.from != move.from && it.to == move.to && state.pieceAt(it.from)?.type == piece.type
            }
            if (others.isNotEmpty()) {
                val sameFile = others.any { Squares.fileOf(it.from) == Squares.fileOf(move.from) }
                val sameRank = others.any { Squares.rankOf(it.from) == Squares.rankOf(move.from) }
                if (!sameFile) {
                    sb.append(('a'.code + Squares.fileOf(move.from)).toChar())
                } else if (!sameRank) {
                    sb.append(('1'.code + Squares.rankOf(move.from)).toChar())
                } else {
                    sb.append(Squares.name(move.from))
                }
            }
            if (move.isCapture) sb.append('x')
            sb.append(Squares.name(move.to))
        }
        sb.append(suffix)
        return sb.toString()
    }

    /** Recursive move-generation verification counter (perft). */
    fun perft(state: BoardState, depth: Int): Long {
        if (depth <= 0) return 1L
        val moves = legalMoves(state)
        if (depth == 1) return moves.size.toLong()
        var nodes = 0L
        for (m in moves) {
            nodes += perft(applyMove(state, m), depth - 1)
        }
        return nodes
    }
}
