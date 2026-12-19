package com.reti.app.chess

import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ChessEngineTest {

    @Test
    fun kotlinEngineFindsMateInOne() = runTest {
        // White Q on f7, K on g6, Black K on h8 -> Qg7# / Qf8# / Qh7# is mate in 1
        val state = BoardState.fromFen("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1")
        val engine = KotlinChessEngine(Random(42))
        val move = engine.chooseMove(state, emptyList(), state.toFen(), Difficulty.CLUB)
        assertNotNull(move)
        val after = MoveGen.applyMove(state, move)
        assertEquals(GameOutcome.WHITE_WINS_CHECKMATE, GameRules.evaluateOutcome(after))
    }

    @Test
    fun kotlinEngineCapturesFreeQueen() = runTest {
        // Black Queen hanging on d4 in front of White Rook on d1
        val state = BoardState.fromFen("4k3/8/8/8/3q4/8/8/3R2K1 w - - 0 1")
        val engine = KotlinChessEngine(Random(7))
        val move = engine.chooseMove(state, emptyList(), state.toFen(), Difficulty.STRONG)
        assertNotNull(move)
        assertEquals("d1d4", move.uci())
    }

    @Test
    fun kotlinEngineAllTiersReturnLegalMoves() = runTest {
        val state = BoardState.INITIAL
        val engine = KotlinChessEngine(Random(123))
        val legal = MoveGen.legalMoves(state).toSet()
        for (tier in Difficulty.entries) {
            val move = engine.chooseMove(state, emptyList(), BoardState.INITIAL_FEN, tier)
            assertNotNull(move, "Expected move for tier $tier")
            assertTrue(move in legal, "Move must be legal for tier $tier")
        }
    }

    @Test
    fun maia3CodecTokenizationAndPromotionIndices() {
        val init = BoardState.INITIAL
        val tokensW = Maia3Codec.tokenizeBoard(init)
        // White pawn on a2 (sq = 8) -> channel 0
        assertEquals(1.0f, tokensW[8 * 12 + 0])
        // White king on e1 (sq = 4) -> channel 5
        assertEquals(1.0f, tokensW[4 * 12 + 5])
        // Black king on e8 (sq = 60) -> channel 11
        assertEquals(1.0f, tokensW[60 * 12 + 11])

        // After 1. e4, Black is to move -> mirrored vertically & colors swapped:
        // Black king on e8 becomes e1 (sq = 4) -> own king channel 5
        val afterE4 = MoveGen.applyMove(init, MoveGen.parseUci(init, "e2e4")!!)
        val tokensB = Maia3Codec.tokenizeBoard(afterE4)
        assertEquals(1.0f, tokensB[4 * 12 + 5])
        // White's e4 pawn (sq = 28 -> mirror sq = 28 xor 56 = 36 = e5) -> opponent pawn channel 6
        assertEquals(1.0f, tokensB[36 * 12 + 6])

        // Promotion index check: a7a8q for White -> 4096 + (0*8 + 0)*4 + 0 = 4096
        val promoW = ChessMove(Squares.parse("a7"), Squares.parse("a8"), promotion = PieceType.QUEEN)
        assertEquals(4096, Maia3Codec.moveToPolicyIndex(promoW, Side.WHITE))

        // Black promotion a2a1n mirrors to a7a8n -> 4096 + (0*8 + 0)*4 + 3 = 4099
        val promoB = ChessMove(Squares.parse("a2"), Squares.parse("a1"), promotion = PieceType.KNIGHT)
        assertEquals(4099, Maia3Codec.moveToPolicyIndex(promoB, Side.BLACK))
    }

    @Test
    fun maia3EngineDelegatesToRunnerAndFallsBackWhenUnavailable() = runTest {
        val state = BoardState.INITIAL
        val e2e4 = MoveGen.parseUci(state, "e2e4")!!
        val e2e4Idx = Maia3Codec.moveToPolicyIndex(e2e4, Side.WHITE)

        val stubRunner = object : MaiaModelRunner {
            override suspend fun runInference(tokens: FloatArray, eloSelf: Float, eloOppo: Float): MaiaRawOutput {
                val logits = FloatArray(Maia3Codec.POLICY_SIZE) { -10f }
                logits[e2e4Idx] = 10f
                return MaiaRawOutput(logits)
            }
            override fun close() = Unit
        }
        val maia = Maia3Engine(stubRunner, fallback = KotlinChessEngine(Random(1)), random = Random(1))
        val chosen = maia.chooseMove(state, emptyList(), BoardState.INITIAL_FEN, Difficulty.MASTER)
        assertEquals("e2e4", chosen?.uci())

        val failingRunner = object : MaiaModelRunner {
            override suspend fun runInference(tokens: FloatArray, eloSelf: Float, eloOppo: Float): MaiaRawOutput? = null
            override fun close() = Unit
        }
        val maiaFallback = Maia3Engine(failingRunner, fallback = KotlinChessEngine(Random(7)))
        val fallbackMove = maiaFallback.chooseMove(state, emptyList(), BoardState.INITIAL_FEN, Difficulty.CASUAL)
        assertNotNull(fallbackMove)
        assertTrue(fallbackMove in MoveGen.legalMoves(state))
    }
}
