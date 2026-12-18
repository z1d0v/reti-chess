package com.reti.app.chess

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.nio.FloatBuffer
import kotlin.random.Random

/**
 * On-device Maia-3 (5M FP16 ONNX) neural chess engine via ONNX Runtime.
 *
 * Lazily initializes the ONNX session only when the user enables Maia-3 in Settings,
 * keeping cold startup zero-cost when using the default Built-in Kotlin engine.
 * Falls back transparently to [fallback] if model loading ever fails.
 */
class Maia3Engine(
    private val appContext: Context,
    private val fallback: KotlinChessEngine = KotlinChessEngine(),
    private val random: Random = Random.Default,
) : ChessEngine {

    companion object {
        const val ASSET_MODEL_PATH = "maia3-5m.fp16.onnx"
    }

    private val loadMutex = Mutex()
    private var env: OrtEnvironment? = null
    private var session: OrtSession? = null
    private var loadFailed = false

    private suspend fun ensureSession(): Pair<OrtEnvironment, OrtSession>? {
        session?.let { s -> env?.let { e -> return e to s } }
        if (loadFailed) return null
        return loadMutex.withLock {
            session?.let { s -> env?.let { e -> return@withLock e to s } }
            if (loadFailed) return@withLock null
            withContext(Dispatchers.IO) {
                try {
                    val ortEnv = OrtEnvironment.getEnvironment()
                    val opts = OrtSession.SessionOptions().apply {
                        // Required per bqrio/maia3-onnx: avoids SimplifiedLayerNormFusion bug on fp16 casts.
                        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
                        setIntraOpNumThreads(2)
                    }
                    val modelBytes = appContext.assets.open(ASSET_MODEL_PATH).use { it.readBytes() }
                    val ortSession = ortEnv.createSession(modelBytes, opts)
                    env = ortEnv
                    session = ortSession
                    ortEnv to ortSession
                } catch (_: Throwable) {
                    loadFailed = true
                    null
                }
            }
        }
    }

    override suspend fun chooseMove(
        state: BoardState,
        playedUciMoves: List<String>,
        initialFen: String,
        difficulty: Difficulty,
        positionHistoryHashes: Set<Long>,
    ): ChessMove? {
        val legal = MoveGen.legalMoves(state)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal[0]

        val (ortEnv, ortSession) = ensureSession()
            ?: return fallback.chooseMove(state, playedUciMoves, initialFen, difficulty, positionHistoryHashes)

        return withContext(Dispatchers.Default) {
            try {
                val tokenArray = Maia3Codec.tokenizeBoard(state)
                val elo = difficulty.targetElo.toFloat()

                val tokensTensor = OnnxTensor.createTensor(
                    ortEnv,
                    FloatBuffer.wrap(tokenArray),
                    longArrayOf(1L, 64L, 12L),
                )
                val eloSelfTensor = OnnxTensor.createTensor(
                    ortEnv,
                    FloatBuffer.wrap(floatArrayOf(elo)),
                    longArrayOf(1L),
                )
                val eloOppoTensor = OnnxTensor.createTensor(
                    ortEnv,
                    FloatBuffer.wrap(floatArrayOf(elo)),
                    longArrayOf(1L),
                )

                tokensTensor.use { tTok ->
                    eloSelfTensor.use { tSelf ->
                        eloOppoTensor.use { tOppo ->
                            val inputs = mapOf(
                                "tokens" to tTok,
                                "elo_self" to tSelf,
                                "elo_oppo" to tOppo,
                            )
                            ortSession.run(inputs).use { results ->
                                val raw = results[0].value
                                val logits: FloatArray = when (raw) {
                                    is Array<*> -> raw[0] as FloatArray
                                    is FloatArray -> raw
                                    else -> return@withContext fallback.chooseMove(
                                        state,
                                        playedUciMoves,
                                        initialFen,
                                        difficulty,
                                        positionHistoryHashes,
                                    )
                                }
                                Maia3Codec.selectMoveFromLogits(
                                    logits = logits,
                                    legalMoves = legal,
                                    sideToMove = state.turn,
                                    temperature = Maia3Codec.temperatureFor(difficulty),
                                    random = random,
                                )
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
                fallback.chooseMove(state, playedUciMoves, initialFen, difficulty, positionHistoryHashes)
            }
        }
    }

    fun close() {
        runCatching { session?.close() }
        session = null
    }
}
