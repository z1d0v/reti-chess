package com.reti.app.chess

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.FloatBuffer

/** Android/JVM ONNX Runtime verification test for the bundled Maia-3 (5M FP16) asset model. */
class Maia3OnnxInferenceTest {

    @Test
    fun maia3RealOnnxInferenceWhiteBlackAndPromotion() {
        val modelFile = listOf(
            File("src/main/assets/${Maia3Engine.ASSET_MODEL_PATH}"),
            File("app/src/main/assets/${Maia3Engine.ASSET_MODEL_PATH}"),
        ).firstOrNull { it.isFile }
        assertNotNull("Bundled Maia3-5M ONNX model must exist in assets", modelFile)

        val env = OrtEnvironment.getEnvironment()
        val opts = OrtSession.SessionOptions().apply {
            setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT)
            setIntraOpNumThreads(2)
        }

        env.createSession(modelFile!!.absolutePath, opts).use { session ->
            fun topMove(state: BoardState, elo: Float = 1800f): ChessMove {
                val tokens = Maia3Codec.tokenizeBoard(state)
                val tTok = OnnxTensor.createTensor(env, FloatBuffer.wrap(tokens), longArrayOf(1, 64, 12))
                val tSelf = OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(elo)), longArrayOf(1))
                val tOppo = OnnxTensor.createTensor(env, FloatBuffer.wrap(floatArrayOf(elo)), longArrayOf(1))
                return tTok.use { tok ->
                    tSelf.use { s ->
                        tOppo.use { o ->
                            session.run(mapOf("tokens" to tok, "elo_self" to s, "elo_oppo" to o)).use { res ->
                                val logits = (res[0].value as Array<*>)[0] as FloatArray
                                assertEquals(Maia3Codec.POLICY_SIZE, logits.size)
                                Maia3Codec.selectMoveFromLogits(
                                    logits = logits,
                                    legalMoves = MoveGen.legalMoves(state),
                                    sideToMove = state.turn,
                                    temperature = 0.0f,
                                )
                            }
                        }
                    }
                }
            }

            // 1. Initial position (White): expects main classical opening
            val wMove = topMove(BoardState.INITIAL)
            assertTrue(
                "Expected classical White opening from Maia-3, got ${wMove.uci()}",
                wMove.uci() in setOf("e2e4", "d2d4", "c2c4", "g1f3"),
            )

            // 2. After 1. e4 (Black mirrored): expects classical Black defense
            val afterE4 = MoveGen.applyMove(BoardState.INITIAL, MoveGen.parseUci(BoardState.INITIAL, "e2e4")!!)
            val bMove = topMove(afterE4)
            assertTrue(
                "Expected classical Black reply from Maia-3, got ${bMove.uci()}",
                bMove.uci() in setOf("e7e5", "c7c5", "e7e6", "c7c6", "d7d5", "g8f6", "d7d6"),
            )

            // 3. Clear promotion (White pawn e7 -> e8=Q)
            val promoState = BoardState.fromFen("8/4P3/8/8/8/5k2/8/4K3 w - - 0 1")
            val pMove = topMove(promoState)
            assertEquals("e7e8q", pMove.uci())
        }
    }
}
