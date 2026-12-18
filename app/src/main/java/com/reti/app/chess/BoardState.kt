package com.reti.app.chess

/** Side to move or piece color. */
enum class Side {
    WHITE,
    BLACK;

    fun opposite(): Side = if (this == WHITE) BLACK else WHITE
}

/** Chess piece type ordered to match standard & Maia-3 channel conventions (1..6). */
enum class PieceType(val code: Int, val symbol: Char, val value: Int) {
    PAWN(1, 'P', 1),
    KNIGHT(2, 'N', 3),
    BISHOP(3, 'B', 3),
    ROOK(4, 'R', 5),
    QUEEN(5, 'Q', 9),
    KING(6, 'K', 0);

    companion object {
        val PROMOTIONS: List<PieceType> = listOf(QUEEN, ROOK, BISHOP, KNIGHT)

        fun fromChar(c: Char): PieceType? = when (c.uppercaseChar()) {
            'P' -> PAWN
            'N' -> KNIGHT
            'B' -> BISHOP
            'R' -> ROOK
            'Q' -> QUEEN
            'K' -> KING
            else -> null
        }
    }
}

/** Piece value object for UI and external inspection. */
data class Piece(val side: Side, val type: PieceType) {
    val encoded: Byte
        get() = encodePiece(side, type)

    fun fenChar(): Char = if (side == Side.WHITE) type.symbol else type.symbol.lowercaseChar()
}

/**
 * Compact square encoding matching python-chess & Maia-3:
 * a1 = 0, b1 = 1, ..., h1 = 7, a2 = 8, ..., a8 = 56, ..., h8 = 63.
 */
object Squares {
    const val NONE = -1

    const val A1 = 0; const val B1 = 1; const val C1 = 2; const val D1 = 3
    const val E1 = 4; const val F1 = 5; const val G1 = 6; const val H1 = 7

    const val A8 = 56; const val B8 = 57; const val C8 = 58; const val D8 = 59
    const val E8 = 60; const val F8 = 61; const val G8 = 62; const val H8 = 63

    fun fileOf(sq: Int): Int = sq and 7
    fun rankOf(sq: Int): Int = sq ushr 3
    fun of(file: Int, rank: Int): Int = (rank shl 3) or file
    fun isValid(file: Int, rank: Int): Boolean = (file in 0..7) && (rank in 0..7)

    /** Vertically mirrors a square (a1 <-> a8, e2 <-> e7), matching python-chess board.mirror(). */
    fun mirror(sq: Int): Int = sq xor 56

    fun name(sq: Int): String {
        val f = ('a'.code + fileOf(sq)).toChar()
        val r = ('1'.code + rankOf(sq)).toChar()
        return "$f$r"
    }

    fun parse(text: String): Int {
        if (text.length != 2) return NONE
        val f = text[0].lowercaseChar() - 'a'
        val r = text[1] - '1'
        return if (isValid(f, r)) of(f, r) else NONE
    }
}

/**
 * Compact piece byte encoding:
 * 0 = empty, 1..6 = White P,N,B,R,Q,K, 7..12 = Black P,N,B,R,Q,K.
 */
const val PIECE_EMPTY: Byte = 0
const val PIECE_WP: Byte = 1
const val PIECE_WN: Byte = 2
const val PIECE_WB: Byte = 3
const val PIECE_WR: Byte = 4
const val PIECE_WQ: Byte = 5
const val PIECE_WK: Byte = 6
const val PIECE_BP: Byte = 7
const val PIECE_BN: Byte = 8
const val PIECE_BB: Byte = 9
const val PIECE_BR: Byte = 10
const val PIECE_BQ: Byte = 11
const val PIECE_BK: Byte = 12

fun encodePiece(side: Side, type: PieceType): Byte =
    (if (side == Side.WHITE) type.code else type.code + 6).toByte()

fun pieceSide(code: Byte): Side? = when {
    code in 1..6 -> Side.WHITE
    code in 7..12 -> Side.BLACK
    else -> null
}

fun pieceType(code: Byte): PieceType? = when (val c = code.toInt()) {
    1, 7 -> PieceType.PAWN
    2, 8 -> PieceType.KNIGHT
    3, 9 -> PieceType.BISHOP
    4, 10 -> PieceType.ROOK
    5, 11 -> PieceType.QUEEN
    6, 12 -> PieceType.KING
    else -> null
}

fun decodePiece(code: Byte): Piece? {
    val s = pieceSide(code) ?: return null
    val t = pieceType(code) ?: return null
    return Piece(s, t)
}

/** Castling right bitmask flags. */
object Castling {
    const val WHITE_KING = 1
    const val WHITE_QUEEN = 2
    const val BLACK_KING = 4
    const val BLACK_QUEEN = 8
    const val ALL = WHITE_KING or WHITE_QUEEN or BLACK_KING or BLACK_QUEEN
}

/** Deterministic SplitMix64 Zobrist keys for repetition tracking & transposition table. */
object Zobrist {
    val pieceKeys: Array<LongArray> = Array(13) { LongArray(64) }
    val castlingKeys: LongArray = LongArray(16)
    val epFileKeys: LongArray = LongArray(8)
    val sideToMoveKey: Long

    init {
        var seed = 0x5245544931393231L // "RETI1921"
        fun next(): Long {
            seed += -0x61c8864680b583ebL
            var z = seed
            z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
            z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
            return z xor (z ushr 31)
        }
        for (p in 1..12) {
            for (sq in 0..63) {
                pieceKeys[p][sq] = next()
            }
        }
        for (c in 0..15) castlingKeys[c] = next()
        for (f in 0..7) epFileKeys[f] = next()
        sideToMoveKey = next()
    }

    fun compute(
        squares: ByteArray,
        turn: Side,
        castlingRights: Int,
        enPassantSquare: Int,
    ): Long {
        var h = 0L
        for (sq in 0..63) {
            val p = squares[sq].toInt()
            if (p != 0) h = h xor pieceKeys[p][sq]
        }
        h = h xor castlingKeys[castlingRights and 0xF]
        if (enPassantSquare != Squares.NONE) {
            h = h xor epFileKeys[Squares.fileOf(enPassantSquare)]
        }
        if (turn == Side.BLACK) h = h xor sideToMoveKey
        return h
    }
}

/** A fully described legal chess move. */
data class ChessMove(
    val from: Int,
    val to: Int,
    val promotion: PieceType? = null,
    val captured: PieceType? = null,
    val isEnPassant: Boolean = false,
    val isCastleKingSide: Boolean = false,
    val isCastleQueenSide: Boolean = false,
) {
    val isCapture: Boolean get() = captured != null || isEnPassant
    val isCastle: Boolean get() = isCastleKingSide || isCastleQueenSide

    fun uci(): String {
        val base = Squares.name(from) + Squares.name(to)
        val promo = promotion?.symbol?.lowercaseChar()?.toString() ?: ""
        return base + promo
    }

    fun mirroredUci(): String {
        val base = Squares.name(Squares.mirror(from)) + Squares.name(Squares.mirror(to))
        val promo = promotion?.symbol?.lowercaseChar()?.toString() ?: ""
        return base + promo
    }
}

/** Immutable chess position snapshot. */
class BoardState(
    internal val squares: ByteArray,
    val turn: Side,
    val castlingRights: Int,
    val enPassantSquare: Int,
    val halfMoveClock: Int,
    val fullMoveNumber: Int,
    val zobristHash: Long = Zobrist.compute(squares, turn, castlingRights, enPassantSquare),
) {
    fun rawAt(sq: Int): Byte = squares[sq]

    fun pieceAt(sq: Int): Piece? = decodePiece(squares[sq])

    fun findKing(side: Side): Int {
        val target = if (side == Side.WHITE) PIECE_WK else PIECE_BK
        for (sq in 0..63) {
            if (squares[sq] == target) return sq
        }
        return Squares.NONE
    }

    fun copySquares(): ByteArray = squares.copyOf()

    fun toFen(): String {
        val sb = StringBuilder(72)
        for (rank in 7 downTo 0) {
            var empty = 0
            for (file in 0..7) {
                val p = pieceAt(Squares.of(file, rank))
                if (p == null) {
                    empty++
                } else {
                    if (empty > 0) {
                        sb.append(empty)
                        empty = 0
                    }
                    sb.append(p.fenChar())
                }
            }
            if (empty > 0) sb.append(empty)
            if (rank > 0) sb.append('/')
        }
        sb.append(' ')
        sb.append(if (turn == Side.WHITE) 'w' else 'b')
        sb.append(' ')
        if (castlingRights == 0) {
            sb.append('-')
        } else {
            if ((castlingRights and Castling.WHITE_KING) != 0) sb.append('K')
            if ((castlingRights and Castling.WHITE_QUEEN) != 0) sb.append('Q')
            if ((castlingRights and Castling.BLACK_KING) != 0) sb.append('k')
            if ((castlingRights and Castling.BLACK_QUEEN) != 0) sb.append('q')
        }
        sb.append(' ')
        sb.append(if (enPassantSquare == Squares.NONE) "-" else Squares.name(enPassantSquare))
        sb.append(' ')
        sb.append(halfMoveClock)
        sb.append(' ')
        sb.append(fullMoveNumber)
        return sb.toString()
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BoardState) return false
        return zobristHash == other.zobristHash &&
            turn == other.turn &&
            castlingRights == other.castlingRights &&
            enPassantSquare == other.enPassantSquare &&
            halfMoveClock == other.halfMoveClock &&
            fullMoveNumber == other.fullMoveNumber &&
            squares.contentEquals(other.squares)
    }

    override fun hashCode(): Int {
        var r = zobristHash.hashCode()
        r = 31 * r + halfMoveClock
        r = 31 * r + fullMoveNumber
        return r
    }

    companion object {
        const val INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"

        /**
         * Richard Réti's iconic 1921 endgame study: White to move and draw.
         * One quiet diagonal king walk (1. Kg7!) catches the h-pawn and supports the c-pawn at once.
         */
        const val RETI_1921_STUDY_FEN = "7K/8/k1P5/7p/8/8/8/8 w - - 0 1"

        val INITIAL: BoardState by lazy { fromFen(INITIAL_FEN) }
        val RETI_1921_STUDY: BoardState by lazy { fromFen(RETI_1921_STUDY_FEN) }

        fun fromFen(fen: String): BoardState {
            val parts = fen.trim().split(Regex("\\s+"))
            require(parts.size >= 4) { "Invalid FEN: $fen" }
            val squares = ByteArray(64)
            val rows = parts[0].split('/')
            require(rows.size == 8) { "Invalid FEN board rows: $fen" }
            for (rowIdx in 0..7) {
                val rank = 7 - rowIdx
                var file = 0
                for (ch in rows[rowIdx]) {
                    if (ch in '1'..'8') {
                        file += (ch - '0')
                    } else {
                        val side = if (ch.isUpperCase()) Side.WHITE else Side.BLACK
                        val type = PieceType.fromChar(ch)
                            ?: throw IllegalArgumentException("Invalid FEN piece '$ch' in $fen")
                        require(file in 0..7) { "FEN rank overflow in $fen" }
                        squares[Squares.of(file, rank)] = encodePiece(side, type)
                        file++
                    }
                }
                require(file == 8) { "FEN rank incomplete in $fen" }
            }
            val turn = when (parts[1]) {
                "w" -> Side.WHITE
                "b" -> Side.BLACK
                else -> throw IllegalArgumentException("Invalid side to move in $fen")
            }
            var castling = 0
            if (parts[2] != "-") {
                for (ch in parts[2]) {
                    when (ch) {
                        'K' -> castling = castling or Castling.WHITE_KING
                        'Q' -> castling = castling or Castling.WHITE_QUEEN
                        'k' -> castling = castling or Castling.BLACK_KING
                        'q' -> castling = castling or Castling.BLACK_QUEEN
                    }
                }
            }
            val ep = if (parts[3] == "-") Squares.NONE else Squares.parse(parts[3])
            val halfMove = parts.getOrNull(4)?.toIntOrNull() ?: 0
            val fullMove = parts.getOrNull(5)?.toIntOrNull() ?: 1
            return BoardState(
                squares = squares,
                turn = turn,
                castlingRights = castling,
                enPassantSquare = ep,
                halfMoveClock = halfMove,
                fullMoveNumber = fullMove,
            )
        }
    }
}
