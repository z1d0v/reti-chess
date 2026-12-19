package com.reti.app.chess

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Pure-Kotlin Maia-3 (5M FP16) neural chess engine backed by a platform [MaiaModelRunner].
 *
 * Keeps board tokenization, Elo conditioning, temperature-controlled legal-move sampling,
 * and automatic fallback to [fallback] 100% shared across Android and iOS.
 */
class Maia3Engine(
    private val modelRunner: MaiaModelRunner,
    private val fallback: KotlinChessEngine = KotlinChessEngine(),
    private val random: Random = Random.Default,
) : ChessEngine {

    companion object {
        const val ASSET_MODEL_PATH = "maia3-5m.fp16.onnx"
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

        val effectiveElo = targetEloOverride ?: difficulty.targetElo
        return withContext(Dispatchers.Default) {
            try {
                val tokenArray = Maia3Codec.tokenizeBoard(state)
                val elo = effectiveElo.toFloat()
                val raw = modelRunner.runInference(
                    tokens = tokenArray,
                    eloSelf = elo,
                    eloOppo = elo,
                ) ?: return@withContext fallback.chooseMove(
                    state,
                    playedUciMoves,
                    initialFen,
                    difficulty,
                    positionHistoryHashes,
                    targetEloOverride,
                )
                Maia3Codec.selectMoveFromLogits(
                    logits = raw.policyLogits,
                    legalMoves = legal,
                    sideToMove = state.turn,
                    temperature = Maia3Codec.temperatureForElo(effectiveElo),
                    random = random,
                )
            } catch (_: Throwable) {
                fallback.chooseMove(
                    state,
                    playedUciMoves,
                    initialFen,
                    difficulty,
                    positionHistoryHashes,
                    targetEloOverride,
                )
            }
        }
    }

    fun close() {
        modelRunner.close()
    }
}
