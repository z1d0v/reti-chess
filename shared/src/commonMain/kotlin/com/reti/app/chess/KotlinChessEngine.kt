package com.reti.app.chess

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Lightweight, zero-dependency pure-Kotlin chess engine.
 *
 * Uses iterative-deepening Negamax with Alpha-Beta pruning, Quiescence search,
 * a fixed-size Transposition Table, MVV-LVA + Killer move ordering, and tapered
 * PeSTO evaluation — tuned across 5 calm human-like difficulty tiers from
 * kid-friendly Sprout (~600) up to Master.
 */
class KotlinChessEngine(
    private val random: Random = Random.Default,
) : ChessEngine {

    companion object {
        private const val INF = 100_000
        private const val MATE_SCORE = 90_000
        private const val TT_SIZE = 1 shl 16
        private const val TT_MASK = TT_SIZE - 1
        private const val FLAG_EXACT = 0
        private const val FLAG_LOWER = 1
        private const val FLAG_UPPER = 2

        // Tapered PeSTO material weights (index 1..6: P, N, B, R, Q, K)
        private val MG_VALUE = intArrayOf(0, 82, 337, 365, 477, 1025, 0)
        private val EG_VALUE = intArrayOf(0, 94, 281, 297, 512, 936, 0)
        private val PHASE_WEIGHT = intArrayOf(0, 0, 1, 1, 2, 4, 0)

        // PeSTO tables oriented from White's perspective with rank 8 first (index 0 = a8 .. 63 = h1).
        private val MG_PAWN = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            98, 134, 61, 95, 68, 126, 34, -11,
            -6, 7, 26, 31, 65, 56, 25, -20,
            -14, 13, 6, 21, 23, 12, 17, -23,
            -27, -2, -5, 12, 17, 6, 10, -25,
            -26, -4, -4, -10, 3, 3, 33, -12,
            -35, -1, -20, -23, -15, 24, 38, -22,
            0, 0, 0, 0, 0, 0, 0, 0,
        )
        private val EG_PAWN = intArrayOf(
            0, 0, 0, 0, 0, 0, 0, 0,
            178, 173, 158, 134, 147, 132, 165, 187,
            94, 100, 85, 67, 56, 53, 82, 84,
            32, 24, 13, 5, -2, 4, 17, 17,
            13, 9, -3, -7, -7, -8, 3, -1,
            4, 7, -6, 1, 0, -5, -1, -8,
            13, 8, 8, 10, 13, 0, 2, -7,
            0, 0, 0, 0, 0, 0, 0, 0,
        )
        private val MG_KNIGHT = intArrayOf(
            -167, -89, -34, -49, 61, -97, -15, -107,
            -73, -41, 72, 36, 23, 62, 7, -17,
            -47, 60, 37, 65, 84, 129, 73, 44,
            -9, 17, 19, 53, 37, 69, 18, 22,
            -13, 4, 16, 13, 28, 19, 21, -8,
            -23, -9, 12, 10, 19, 17, 25, -16,
            -29, -53, -12, -3, -1, 18, -14, -19,
            -105, -21, -58, -33, -17, -28, -19, -23,
        )
        private val EG_KNIGHT = intArrayOf(
            -58, -38, -13, -28, -31, -27, -63, -99,
            -25, -8, -25, -2, -9, -25, -24, -52,
            -24, -20, 10, 9, -1, -9, -19, -41,
            -17, 3, 22, 22, 22, 11, 8, -18,
            -18, -6, 16, 25, 16, 17, 4, -18,
            -23, -3, -1, 15, 10, -3, -20, -22,
            -42, -20, -10, -5, -2, -20, -23, -44,
            -29, -51, -23, -15, -22, -18, -50, -64,
        )
        private val MG_BISHOP = intArrayOf(
            -29, 4, -82, -37, -25, -42, 7, -8,
            -26, 16, -18, -13, 30, 59, 18, -47,
            -16, 37, 43, 40, 35, 50, 37, -2,
            -4, 5, 19, 50, 37, 37, 7, -2,
            -6, 13, 13, 26, 34, 12, 10, 4,
            0, 15, 15, 15, 14, 27, 18, 10,
            4, 15, 16, 0, 7, 21, 33, 1,
            -33, -3, -14, -21, -13, -12, -39, -21,
        )
        private val EG_BISHOP = intArrayOf(
            -14, -21, -11, -8, -7, -9, -17, -24,
            -8, -4, 7, -12, -3, -13, -4, -14,
            2, -8, 0, -1, -2, 6, 0, 4,
            -3, 9, 12, 9, 14, 10, 3, 2,
            -6, 3, 13, 19, 7, 10, -3, -9,
            -12, -3, 8, 10, 13, 3, -7, -15,
            -14, -18, -7, -1, 4, -9, -15, -27,
            -23, -9, -23, -5, -9, -16, -5, -17,
        )
        private val MG_ROOK = intArrayOf(
            32, 42, 32, 51, 63, 9, 31, 43,
            27, 32, 58, 62, 80, 67, 26, 44,
            -5, 19, 26, 36, 17, 45, 61, 16,
            -24, -11, 7, 26, 24, 35, -8, -20,
            -36, -26, -12, -1, 9, -7, 6, -23,
            -45, -25, -16, -17, 3, 0, -5, -33,
            -44, -16, -20, -9, -1, 11, -6, -71,
            -19, -13, 1, 17, 16, 7, -37, -26,
        )
        private val EG_ROOK = intArrayOf(
            13, 10, 18, 15, 12, 12, 8, 5,
            11, 13, 13, 11, -3, 3, 8, 3,
            7, 7, 7, 5, 4, -3, -5, -3,
            4, 3, 13, 1, 2, 1, -1, 2,
            3, 5, 8, 4, -5, -6, -8, -11,
            -4, 0, -5, -1, -7, -12, -8, -16,
            -6, -6, 0, 2, -9, -9, -11, -3,
            -9, 2, 3, -1, -5, -13, 4, -20,
        )
        private val MG_QUEEN = intArrayOf(
            -28, 0, 29, 12, 59, 44, 43, 45,
            -24, -39, -5, 1, -16, 57, 28, 54,
            -13, -17, 7, 8, 29, 56, 47, 57,
            -27, -27, -16, -16, -1, 17, -2, 1,
            -9, -26, -9, -10, -2, -4, 3, -3,
            -14, 2, -11, -2, -5, 2, 14, 5,
            -35, -8, 11, 2, 8, 15, -3, 1,
            -1, -18, -9, 10, -15, -25, -31, -50,
        )
        private val EG_QUEEN = intArrayOf(
            -9, 22, 22, 27, 27, 19, 10, 20,
            -17, 20, 32, 41, 58, 25, 30, 0,
            -20, 6, 9, 49, 47, 35, 19, 9,
            3, 22, 24, 45, 57, 40, 57, 36,
            -18, 28, 19, 47, 31, 34, 39, 23,
            -16, -27, 15, 6, 9, 17, 10, 5,
            -22, -23, -30, -16, -16, -23, -36, -32,
            -33, -28, -22, -43, -5, -32, -20, -41,
        )
        private val MG_KING = intArrayOf(
            -65, 23, 16, -15, -56, -34, 2, 13,
            29, -1, -20, -7, -8, -4, -38, -29,
            -9, 24, 2, -16, -20, 6, 22, -22,
            -17, -20, -12, -27, -30, -25, -14, -36,
            -49, -1, -27, -39, -46, -44, -33, -51,
            -14, -14, -22, -46, -44, -30, -15, -27,
            1, 7, -8, -64, -43, -16, 9, 8,
            -15, 36, 12, -54, 8, -28, 24, 14,
        )
        private val EG_KING = intArrayOf(
            -74, -35, -18, -18, -11, 15, 4, -17,
            -12, 17, 14, 17, 17, 38, 23, 11,
            10, 17, 23, 15, 20, 45, 44, 13,
            -8, 22, 24, 27, 26, 33, 26, 3,
            -18, -4, 21, 24, 27, 23, 9, -11,
            -19, -3, 11, 21, 23, 16, 7, -9,
            -27, -11, 4, 13, 14, 4, -5, -17,
            -53, -34, -21, -11, -28, -14, -24, -43,
        )

        // Pre-indexed by [pieceCode 1..12][sq 0..63] where sq uses a1=0..h8=63
        private val MG_PST = Array(13) { IntArray(64) }
        private val EG_PST = Array(13) { IntArray(64) }

        init {
            val mgSrc = arrayOf(null, MG_PAWN, MG_KNIGHT, MG_BISHOP, MG_ROOK, MG_QUEEN, MG_KING)
            val egSrc = arrayOf(null, EG_PAWN, EG_KNIGHT, EG_BISHOP, EG_ROOK, EG_QUEEN, EG_KING)
            for (typeCode in 1..6) {
                val mg = mgSrc[typeCode]!!
                val eg = egSrc[typeCode]!!
                for (sq in 0..63) {
                    // For White: a8 (rank 7, file 0) -> pst index 0, so pstIdx = (7 - rank)*8 + file = sq xor 56
                    val whitePstIdx = sq xor 56
                    // For Black: mirrored vertically -> a1 (rank 0, file 0) -> pst index 0 = sq
                    val blackPstIdx = sq
                    MG_PST[typeCode][sq] = MG_VALUE[typeCode] + mg[whitePstIdx]
                    EG_PST[typeCode][sq] = EG_VALUE[typeCode] + eg[whitePstIdx]
                    MG_PST[typeCode + 6][sq] = MG_VALUE[typeCode] + mg[blackPstIdx]
                    EG_PST[typeCode + 6][sq] = EG_VALUE[typeCode] + eg[blackPstIdx]
                }
            }
        }
    }

    private val ttHash = LongArray(TT_SIZE)
    private val ttDepth = ByteArray(TT_SIZE)
    private val ttFlag = ByteArray(TT_SIZE)
    private val ttScore = IntArray(TT_SIZE)
    private val ttMove = IntArray(TT_SIZE)

    private val killer1 = IntArray(64)
    private val killer2 = IntArray(64)

    private var nodes = 0
    private var searchStart: TimeMark? = null
    private var searchBudgetMs = Long.MAX_VALUE
    private var aborted = false

    private data class TierConfig(
        val maxDepth: Int,
        val timeBudgetMs: Long,
        val maxBookPly: Int,
        val softmaxTemp: Double,
        val maxCandidateGapCp: Int,
        val useQuiescence: Boolean,
    )

    private fun configForElo(elo: Int): TierConfig {
        val clamped = elo.coerceIn(600, 2400)
        return when {
            clamped <= 750 -> TierConfig(
                maxDepth = 1,
                timeBudgetMs = 100L,
                maxBookPly = 2,
                softmaxTemp = 260.0 - (clamped - 600) * 0.45,
                maxCandidateGapCp = 420 - ((clamped - 600) * 0.65).toInt(),
                useQuiescence = false,
            )
            clamped <= 1150 -> {
                val t = (clamped - 750) / 400.0
                TierConfig(
                    maxDepth = 2,
                    timeBudgetMs = (140L + (t * 80.0).toLong()),
                    maxBookPly = if (clamped < 950) 3 else 4,
                    softmaxTemp = 175.0 - t * 90.0,
                    maxCandidateGapCp = (290 - t * 130.0).toInt(),
                    useQuiescence = clamped >= 850,
                )
            }
            clamped <= 1550 -> {
                val t = (clamped - 1150) / 400.0
                TierConfig(
                    maxDepth = if (clamped < 1450) 3 else 4,
                    timeBudgetMs = (240L + (t * 140.0).toLong()),
                    maxBookPly = 6,
                    softmaxTemp = 75.0 - t * 48.0,
                    maxCandidateGapCp = (145 - t * 85.0).toInt(),
                    useQuiescence = true,
                )
            }
            clamped <= 1950 -> {
                val t = (clamped - 1550) / 400.0
                TierConfig(
                    maxDepth = 5,
                    timeBudgetMs = (420L + (t * 220.0).toLong()),
                    maxBookPly = 8,
                    softmaxTemp = 22.0 - t * 16.0,
                    maxCandidateGapCp = (45 - t * 33.0).toInt(),
                    useQuiescence = true,
                )
            }
            else -> TierConfig(
                maxDepth = 6,
                timeBudgetMs = if (clamped >= 2300) 1_150L else 950L,
                maxBookPly = 10,
                softmaxTemp = 0.0,
                maxCandidateGapCp = 0,
                useQuiescence = true,
            )
        }
    }

    private fun configFor(difficulty: Difficulty): TierConfig = when (difficulty) {
        Difficulty.SPROUT -> TierConfig(
            maxDepth = 1,
            timeBudgetMs = 100L,
            maxBookPly = 2,
            softmaxTemp = 260.0,
            maxCandidateGapCp = 420,
            useQuiescence = false,
        )
        Difficulty.CASUAL -> TierConfig(
            maxDepth = 2,
            timeBudgetMs = 180L,
            maxBookPly = 4,
            softmaxTemp = 115.0,
            maxCandidateGapCp = 220,
            useQuiescence = true,
        )
        Difficulty.CLUB -> TierConfig(
            maxDepth = 3,
            timeBudgetMs = 300L,
            maxBookPly = 6,
            softmaxTemp = 45.0,
            maxCandidateGapCp = 95,
            useQuiescence = true,
        )
        Difficulty.STRONG -> TierConfig(
            maxDepth = 5,
            timeBudgetMs = 520L,
            maxBookPly = 8,
            softmaxTemp = 12.0,
            maxCandidateGapCp = 22,
            useQuiescence = true,
        )
        Difficulty.MASTER -> TierConfig(
            maxDepth = 6,
            timeBudgetMs = 950L,
            maxBookPly = 10,
            softmaxTemp = 0.0,
            maxCandidateGapCp = 0,
            useQuiescence = true,
        )
    }

    /**
     * Evaluates the centipawn loss (0 = optimal move, higher = worse slip) of [playedMove] from [before]
     * using a fast depth-2 alpha-beta + quiescence probe (~15–35 ms) for offline Ascent accuracy scoring.
     */
    fun evaluateMoveCentipawnLoss(before: BoardState, playedMove: ChessMove): Int {
        val legal = MoveGen.legalMoves(before)
        if (legal.size <= 1) return 0

        nodes = 0
        aborted = false
        searchStart = TimeSource.Monotonic.markNow()
        searchBudgetMs = 55L
        killer1.fill(0)
        killer2.fill(0)

        val ctx = kotlin.coroutines.EmptyCoroutineContext
        var bestScore = -INF
        var playedScore = -INF
        val ordered = orderMoves(before, legal, 0, packMove(playedMove))

        for (m in ordered) {
            if (shouldStop()) break
            val child = MoveGen.applyMove(before, m)
            val score = -negamax(child, depth = 1, alphaInit = -INF, beta = INF, ply = 1, useQuiescence = true, coroutineCtx = ctx)
            if (aborted) break
            if (score > bestScore) bestScore = score
            if (m.from == playedMove.from && m.to == playedMove.to && m.promotion == playedMove.promotion) {
                playedScore = score
            }
        }
        if (playedScore == -INF) {
            val child = MoveGen.applyMove(before, playedMove)
            aborted = false
            searchBudgetMs = 25L
            searchStart = TimeSource.Monotonic.markNow()
            playedScore = -negamax(child, depth = 1, alphaInit = -INF, beta = INF, ply = 1, useQuiescence = true, coroutineCtx = ctx)
            if (playedScore > bestScore) bestScore = playedScore
        }
        if (bestScore == -INF) return 0

        // Clamp forced mate scores into a fair centipawn window so missing a mate-in-2 counts as a heavy blunder (~450 cp)
        // without exploding averages on otherwise clean games.
        val normBest = bestScore.coerceIn(-1200, 1200)
        val normPlayed = playedScore.coerceIn(-1200, 1200)
        return (normBest - normPlayed).coerceIn(0, 900)
    }

    override suspend fun chooseMove(
        state: BoardState,
        playedUciMoves: List<String>,
        initialFen: String,
        difficulty: Difficulty,
        positionHistoryHashes: Set<Long>,
        targetEloOverride: Int?,
    ): ChessMove? {
        val legal = MoveGen.legalMoves(state)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal[0]

        val cfg = if (targetEloOverride != null) configForElo(targetEloOverride) else configFor(difficulty)

        // 1. Opening book for lively, varied classical play
        if (playedUciMoves.size < cfg.maxBookPly && initialFen == BoardState.INITIAL_FEN) {
            val bookUci = OpeningBook.pickBookMove(playedUciMoves, initialFen, random)
            if (bookUci != null) {
                MoveGen.parseUci(state, bookUci)?.let { return it }
            }
        }

        // 2. Iterative deepening search
        val coroutineCtx = currentCoroutineContext()
        nodes = 0
        aborted = false
        searchStart = TimeSource.Monotonic.markNow()
        searchBudgetMs = cfg.timeBudgetMs
        killer1.fill(0)
        killer2.fill(0)

        var scoredRootMoves: List<Pair<ChessMove, Int>> = legal.map { it to 0 }
        var bestMove: ChessMove = legal[0]

        for (depth in 1..cfg.maxDepth) {
            if (!coroutineCtx.isActive) break
            val depthScores = ArrayList<Pair<ChessMove, Int>>(legal.size)
            val ordered = orderMoves(state, legal, 0, packMove(bestMove))
            var alpha = -INF
            val beta = INF
            var completedDepth = true

            for ((idx, move) in ordered.withIndex()) {
                if (!coroutineCtx.isActive || shouldStop()) {
                    aborted = true
                    completedDepth = false
                    break
                }
                val child = MoveGen.applyMove(state, move)
                // Slight penalty for repeating a position when not losing
                val score = if (child.zobristHash in positionHistoryHashes && evaluate(state) > 30) {
                    0
                } else {
                    val raw = if (cfg.softmaxTemp > 0.0) {
                        // Full-window root evaluation when sampling human-like candidates
                        -negamax(child, depth - 1, -INF, INF, 1, cfg.useQuiescence, coroutineCtx)
                    } else if (idx == 0) {
                        -negamax(child, depth - 1, -beta, -alpha, 1, cfg.useQuiescence, coroutineCtx)
                    } else {
                        var s = -negamax(child, depth - 1, -alpha - 1, -alpha, 1, cfg.useQuiescence, coroutineCtx)
                        if (!aborted && s > alpha && s < beta) {
                            s = -negamax(child, depth - 1, -beta, -alpha, 1, cfg.useQuiescence, coroutineCtx)
                        }
                        s
                    }
                    raw
                }
                if (aborted) {
                    completedDepth = false
                    break
                }
                depthScores.add(move to score)
                if (score > alpha) {
                    alpha = score
                    bestMove = move
                }
            }

            if (completedDepth && depthScores.isNotEmpty()) {
                depthScores.sortByDescending { it.second }
                scoredRootMoves = depthScores
                bestMove = depthScores[0].first
                // Stop early if forced mate is found
                if (depthScores[0].second > MATE_SCORE - 100) break
            } else {
                break
            }
        }

        // 3. Temperature-controlled candidate sampling for natural lower tiers
        if (cfg.softmaxTemp <= 0.0 || scoredRootMoves.size <= 1) {
            return bestMove
        }

        val topScore = scoredRootMoves[0].second
        // Always deliver mate-in-1 at 800+ Elo (Casual and above)
        val effectiveElo = targetEloOverride ?: difficulty.targetElo
        if (effectiveElo >= 800 && topScore >= MATE_SCORE - 2) {
            return bestMove
        }

        val candidates = scoredRootMoves.filter { topScore - it.second <= cfg.maxCandidateGapCp }.take(6)
        if (candidates.size == 1) return candidates[0].first

        val weights = DoubleArray(candidates.size)
        var sum = 0.0
        for (i in candidates.indices) {
            val delta = (candidates[i].second - topScore).toDouble()
            val w = exp(delta / cfg.softmaxTemp)
            weights[i] = w
            sum += w
        }
        var roll = random.nextDouble() * sum
        for (i in candidates.indices) {
            roll -= weights[i]
            if (roll <= 0.0) return candidates[i].first
        }
        return candidates[0].first
    }

    private fun shouldStop(): Boolean {
        nodes++
        if ((nodes and 2047) == 0) {
            val elapsed = searchStart?.elapsedNow()?.inWholeMilliseconds ?: 0L
            if (elapsed >= searchBudgetMs) {
                aborted = true
            }
        }
        return aborted
    }

    private fun negamax(
        state: BoardState,
        depth: Int,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        useQuiescence: Boolean,
        coroutineCtx: kotlin.coroutines.CoroutineContext,
    ): Int {
        if (!coroutineCtx.isActive || shouldStop()) {
            aborted = true
            return 0
        }
        if (state.halfMoveClock >= 100 || GameRules.isInsufficientMaterial(state)) {
            return 0
        }

        var alpha = alphaInit
        val hash = state.zobristHash
        val ttIdx = (hash.toInt()) and TT_MASK
        var ttBestPacked = 0
        if (ttHash[ttIdx] == hash) {
            ttBestPacked = ttMove[ttIdx]
            if (ttDepth[ttIdx].toInt() >= depth) {
                val cached = ttScore[ttIdx]
                when (ttFlag[ttIdx].toInt()) {
                    FLAG_EXACT -> return cached
                    FLAG_LOWER -> if (cached >= beta) return cached
                    FLAG_UPPER -> if (cached <= alpha) return cached
                }
            }
        }

        val inCheck = MoveGen.isInCheck(state, state.turn)
        val effectiveDepth = if (inCheck && ply < 12) depth + 1 else depth

        if (effectiveDepth <= 0) {
            return if (useQuiescence) {
                quiescence(state, alpha, beta, ply, coroutineCtx)
            } else {
                evaluate(state)
            }
        }

        val legal = MoveGen.legalMoves(state)
        if (legal.isEmpty()) {
            return if (inCheck) -MATE_SCORE + ply else 0
        }

        val ordered = orderMoves(state, legal, ply, ttBestPacked)
        var bestScore = -INF
        var bestPacked = 0
        val origAlpha = alpha

        for (move in ordered) {
            val child = MoveGen.applyMove(state, move)
            val score = -negamax(child, effectiveDepth - 1, -beta, -alpha, ply + 1, useQuiescence, coroutineCtx)
            if (aborted) return 0
            if (score > bestScore) {
                bestScore = score
                bestPacked = packMove(move)
                if (score > alpha) {
                    alpha = score
                    if (alpha >= beta) {
                        if (!move.isCapture && ply < killer1.size) {
                            killer2[ply] = killer1[ply]
                            killer1[ply] = bestPacked
                        }
                        break
                    }
                }
            }
        }

        val flag = when {
            bestScore <= origAlpha -> FLAG_UPPER
            bestScore >= beta -> FLAG_LOWER
            else -> FLAG_EXACT
        }
        ttHash[ttIdx] = hash
        ttDepth[ttIdx] = effectiveDepth.coerceAtMost(120).toByte()
        ttFlag[ttIdx] = flag.toByte()
        ttScore[ttIdx] = bestScore
        ttMove[ttIdx] = bestPacked

        return bestScore
    }

    private fun quiescence(
        state: BoardState,
        alphaInit: Int,
        beta: Int,
        ply: Int,
        coroutineCtx: kotlin.coroutines.CoroutineContext,
    ): Int {
        if (!coroutineCtx.isActive || shouldStop()) {
            aborted = true
            return 0
        }
        val standPat = evaluate(state)
        if (ply >= 16) return standPat
        var alpha = alphaInit
        if (standPat >= beta) return beta
        if (standPat > alpha) alpha = standPat

        val captures = MoveGen.legalMoves(state, capturesOnly = true)
        if (captures.isEmpty()) return alpha

        val ordered = orderMoves(state, captures, ply, 0)
        for (move in ordered) {
            val child = MoveGen.applyMove(state, move)
            val score = -quiescence(child, -beta, -alpha, ply + 1, coroutineCtx)
            if (aborted) return 0
            if (score >= beta) return beta
            if (score > alpha) alpha = score
        }
        return alpha
    }

    private fun orderMoves(
        state: BoardState,
        moves: List<ChessMove>,
        ply: Int,
        ttPacked: Int,
    ): List<ChessMove> {
        val k1 = if (ply < killer1.size) killer1[ply] else 0
        val k2 = if (ply < killer2.size) killer2[ply] else 0
        return moves.sortedByDescending { move ->
            val packed = packMove(move)
            when {
                packed == ttPacked && ttPacked != 0 -> 1_000_000
                move.promotion == PieceType.QUEEN -> 900_000
                move.isCapture -> {
                    val victim = move.captured?.value ?: 1
                    val attacker = state.pieceAt(move.from)?.type?.value ?: 1
                    500_000 + victim * 100 - attacker
                }
                packed == k1 && k1 != 0 -> 200_000
                packed == k2 && k2 != 0 -> 150_000
                move.isCastle -> 50_000
                else -> 0
            }
        }
    }

    private fun packMove(move: ChessMove): Int {
        val promo = move.promotion?.code ?: 0
        return (move.from shl 10) or (move.to shl 4) or promo
    }

    /** Tapered PeSTO evaluation from the perspective of [state.turn]. */
    fun evaluate(state: BoardState): Int {
        var mgWhite = 0
        var egWhite = 0
        var mgBlack = 0
        var egBlack = 0
        var gamePhase = 0
        var whiteBishops = 0
        var blackBishops = 0
        var whiteKingSq = Squares.E1
        var blackKingSq = Squares.E8

        val sqs = state.squares
        for (sq in 0..63) {
            val code = sqs[sq].toInt()
            if (code == 0) continue
            if (code <= 6) {
                mgWhite += MG_PST[code][sq]
                egWhite += EG_PST[code][sq]
                gamePhase += PHASE_WEIGHT[code]
                if (code == 3) whiteBishops++
                if (code == 6) whiteKingSq = sq
            } else {
                val tc = code - 6
                mgBlack += MG_PST[code][sq]
                egBlack += EG_PST[code][sq]
                gamePhase += PHASE_WEIGHT[tc]
                if (tc == 3) blackBishops++
                if (tc == 6) blackKingSq = sq
            }
        }

        // Bishop pair bonus
        if (whiteBishops >= 2) {
            mgWhite += 30
            egWhite += 45
        }
        if (blackBishops >= 2) {
            mgBlack += 30
            egBlack += 45
        }

        val mgPhase = min(gamePhase, 24)
        val egPhase = 24 - mgPhase
        var score = ((mgWhite - mgBlack) * mgPhase + (egWhite - egBlack) * egPhase) / 24

        // Endgame mop-up: encourage driving lone enemy king to the edge & bringing own king closer
        if (egPhase >= 18 && abs(score) >= 280) {
            val winningKing = if (score > 0) whiteKingSq else blackKingSq
            val losingKing = if (score > 0) blackKingSq else whiteKingSq
            val lkFile = Squares.fileOf(losingKing)
            val lkRank = Squares.rankOf(losingKing)
            val centerDist = max(3 - lkFile, lkFile - 4) + max(3 - lkRank, lkRank - 4)
            val kingsDist = abs(Squares.fileOf(winningKing) - lkFile) + abs(Squares.rankOf(winningKing) - lkRank)
            val mopUp = centerDist * 14 + (14 - kingsDist) * 6
            score += if (score > 0) mopUp else -mopUp
        }

        return if (state.turn == Side.WHITE) score else -score
    }
}
