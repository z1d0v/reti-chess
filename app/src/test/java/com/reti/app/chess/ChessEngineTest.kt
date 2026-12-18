package com.reti.app.chess

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.FloatBuffer
import kotlin.random.Random

class ChessEngineTest {

    @Test
    fun kotlinEngineFindsMateInOne() = runBlocking {
        // White Q on f7, K on g6, Black K on h8 -> Qg7# / Qf8# / Qh7# is mate in 1
        val state = BoardState.fromFen("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1")
        val engine = KotlinChessEngine(Random(42))
        val move = engine.chooseMove(state, emptyList(), state.toFen(), Difficulty.CLUB)
        assertNotNull(move)
        val after = MoveGen.applyMove(state, move!!)
        assertEquals(GameOutcome.WHITE_WINS_CHECKMATE, GameRules.evaluateOutcome(after))
    }

    @Test
    fun kotlinEngineCapturesFreeQueen() = runBlocking {
        // Black Queen hanging on d4 in front of White Rook on d1
        val state = BoardState.fromFen("4k3/8/8/8/3q4/8/8/3R2K1 w - - 0 1")
        val engine = KotlinChessEngine(Random(7))
        val move = engine.chooseMove(state, emptyList(), state.toFen(), Difficulty.STRONG)
        assertNotNull(move)
        assertEquals("d1d4", move!!.uci())
    }

    @Test
    fun kotlinEngineAllTiersReturnLegalMoves() = runBlocking {
        val state = BoardState.INITIAL
        val engine = KotlinChessEngine(Random(123))
        val legal = MoveGen.legalMoves(state).toSet()
        for (tier in Difficulty.entries) {
            val move = engine.chooseMove(state, emptyList(), BoardState.INITIAL_FEN, tier)
            assertNotNull("Expected move for tier $tier", move)
            assertTrue("Move must be legal for tier $tier", move in legal)
        }
    }

    @Test
    fun maia3CodecTokenizationAndPromotionIndices() {
        val init = BoardState.INITIAL
        val tokensW = Maia3Codec.tokenizeBoard(init)
        // White pawn on a2 (sq = 8) -> channel 0
        assertEquals(1.0f, tokensW[8 * 12 + 0], 0.0f)
        // White king on e1 (sq = 4) -> channel 5
        assertEquals(1.0f, tokensW[4 * 12 + 5], 0.0f)
        // Black king on e8 (sq = 60) -> channel 11
        assertEquals(1.0f, tokensW[60 * 12 + 11], 0.0f)

        // After 1. e4, Black is to move -> mirrored vertically & colors swapped:
        // Black king on e8 becomes e1 (sq = 4) -> own king channel 5!
        val afterE4 = MoveGen.applyMove(init, MoveGen.parseUci(init, "e2e4")!!)
        val tokensB = Maia3Codec.tokenizeBoard(afterE4)
        assertEquals(1.0f, tokensB[4 * 12 + 5], 0.0f)
        // White's e4 pawn (sq = 28 -> mirror sq = 28 xor 56 = 36 = e5) -> opponent pawn channel 6!
        assertEquals(1.0f, tokensB[36 * 12 + 6], 0.0f)

        // Promotion index check: a7a8q for White -> 4096 + (0*8 + 0)*4 + 0 = 4096
        val promoW = ChessMove(Squares.parse("a7"), Squares.parse("a8"), promotion = PieceType.QUEEN)
        assertEquals(4096, Maia3Codec.moveToPolicyIndex(promoW, Side.WHITE))

        // Black promotion a2a1n mirrors to a7a8n -> 4096 + (0*8 + 0)*4 + 3 = 4099
        val promoB = ChessMove(Squares.parse("a2"), Squares.parse("a1"), promotion = PieceType.KNIGHT)
        assertEquals(4099, Maia3Codec.moveToPolicyIndex(promoB, Side.BLACK))
    }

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
