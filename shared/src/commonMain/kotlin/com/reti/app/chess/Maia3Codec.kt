package com.reti.app.chess

import kotlin.math.exp
import kotlin.random.Random

/**
 * Bit-exact Maia-3 (Chessformer) board tokenizer & 4,352-move policy decoder.
 *
 * Matches upstream `CSSLab/maia3` (`dataset.py`, `utils.py`, `models.py`) and
 * `bqrio/maia3-onnx` (`maia3-5m.fp16.onnx`):
 * - Input `tokens`: float32 [1, 64, 12], square index `rank * 8 + file` (a1=0 .. h8=63).
 *   When Black is to move, squares are vertically mirrored (`sq xor 56`) and piece colors swapped
 *   so channels 0..5 are always the side-to-move's pieces (P,N,B,R,Q,K) and 6..11 are opponent's.
 * - Input `elo_self`, `elo_oppo`: raw Elo float32 [1] in 0..5000.
 * - Output `logits_move`: float32 [1, 4352]:
 *   - 0..4095: `fromSq * 64 + toSq` (in side-to-move perspective)
 *   - 4096..4351: promotions from rank 7 (index 6) to rank 8 (index 7):
 *     `4096 + (fromFile * 8 + toFile) * 4 + promoIdx` where Q=0, R=1, B=2, N=3.
 */
object Maia3Codec {

    const val TOKEN_ELEMENTS = 64 * 12
    const val POLICY_SIZE = 4352

    /** Encodes [state] into a flat [64 * 12] float32 buffer in row-major `[square, channel]` order. */
    fun tokenizeBoard(state: BoardState): FloatArray {
        val tokens = FloatArray(TOKEN_ELEMENTS)
        val mirror = state.turn == Side.BLACK
        val sqs = state.squares

        for (sq in 0..63) {
            val code = sqs[sq]
            if (code == PIECE_EMPTY) continue
            val type = pieceType(code) ?: continue
            val side = pieceSide(code) ?: continue

            val outSq = if (mirror) Squares.mirror(sq) else sq
            val isOwn = side == state.turn
            val channel = (type.code - 1) + if (isOwn) 0 else 6
            tokens[outSq * 12 + channel] = 1.0f
        }
        return tokens
    }

    /** Maps a legal [move] played by [sideToMove] to its exact index in Maia-3's 4,352 logit vector. */
    fun moveToPolicyIndex(move: ChessMove, sideToMove: Side): Int {
        val mirror = sideToMove == Side.BLACK
        val fromSq = if (mirror) Squares.mirror(move.from) else move.from
        val toSq = if (mirror) Squares.mirror(move.to) else move.to

        val promo = move.promotion
        if (promo == null) {
            return fromSq * 64 + toSq
        }
        val fromFile = Squares.fileOf(fromSq)
        val toFile = Squares.fileOf(toSq)
        val promoIdx = when (promo) {
            PieceType.QUEEN -> 0
            PieceType.ROOK -> 1
            PieceType.BISHOP -> 2
            PieceType.KNIGHT -> 3
            else -> 0
        }
        return 4096 + (fromFile * 8 + toFile) * 4 + promoIdx
    }

    /**
     * Masks [logits] to [legalMoves], applies temperature-scaled softmax + top-p nucleus sampling,
     * and returns the chosen human-like [ChessMove].
     */
    fun selectMoveFromLogits(
        logits: FloatArray,
        legalMoves: List<ChessMove>,
        sideToMove: Side,
        temperature: Float,
        topP: Float = 0.90f,
        random: Random = Random.Default,
    ): ChessMove {
        require(legalMoves.isNotEmpty()) { "No legal moves" }
        if (legalMoves.size == 1) return legalMoves[0]

        val scored = ArrayList<Pair<ChessMove, Float>>(legalMoves.size)
        var maxLogit = Float.NEGATIVE_INFINITY
        for (m in legalMoves) {
            val idx = moveToPolicyIndex(m, sideToMove)
            val v = if (idx in logits.indices) logits[idx] else -1e9f
            if (v > maxLogit) maxLogit = v
            scored.add(m to v)
        }
        scored.sortByDescending { it.second }

        if (temperature <= 0.01f) {
            return scored[0].first
        }

        // Numerically stable temperature softmax
        val invTemp = 1.0 / temperature.toDouble()
        val probs = DoubleArray(scored.size)
        var sum = 0.0
        for (i in scored.indices) {
            val p = exp(((scored[i].second - maxLogit).toDouble()) * invTemp)
            probs[i] = p
            sum += p
        }
        for (i in probs.indices) probs[i] /= sum

        // Top-p nucleus truncation
        var cumulative = 0.0
        var cutoff = probs.size
        for (i in probs.indices) {
            cumulative += probs[i]
            if (cumulative >= topP.toDouble()) {
                cutoff = i + 1
                break
            }
        }
        val renormSum = probs.take(cutoff).sum()
        var roll = random.nextDouble() * renormSum
        for (i in 0 until cutoff) {
            roll -= probs[i]
            if (roll <= 0.0) return scored[i].first
        }
        return scored[0].first
    }

    /** Recommended sampling temperature for each Reti difficulty tier. */
    fun temperatureFor(difficulty: Difficulty): Float = temperatureForElo(difficulty.targetElo)

    /** Smoothly interpolates sampling temperature for continuous Elo ratings (used by Ascent). */
    fun temperatureForElo(elo: Int): Float {
        val anchors = intArrayOf(600, 1000, 1400, 1800, 2200, 2400)
        val temps = floatArrayOf(0.85f, 0.60f, 0.42f, 0.24f, 0.12f, 0.08f)
        if (elo <= anchors.first()) return temps.first()
        if (elo >= anchors.last()) return temps.last()
        for (i in 0 until anchors.lastIndex) {
            val lo = anchors[i]
            val hi = anchors[i + 1]
            if (elo in lo..hi) {
                val t = (elo - lo).toFloat() / (hi - lo).toFloat()
                return temps[i] + (temps[i + 1] - temps[i]) * t
            }
        }
        return 0.42f
    }
}
