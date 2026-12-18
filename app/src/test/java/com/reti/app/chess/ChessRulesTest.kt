package com.reti.app.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChessRulesTest {

    @Test
    fun initialPositionPerft() {
        val state = BoardState.INITIAL
        assertEquals(20L, MoveGen.perft(state, 1))
        assertEquals(400L, MoveGen.perft(state, 2))
        assertEquals(8_902L, MoveGen.perft(state, 3))
        assertEquals(197_281L, MoveGen.perft(state, 4))
    }

    @Test
    fun kiwipetePerft() {
        val state = BoardState.fromFen("r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1")
        assertEquals(48L, MoveGen.perft(state, 1))
        assertEquals(2_039L, MoveGen.perft(state, 2))
        assertEquals(97_862L, MoveGen.perft(state, 3))
    }

    @Test
    fun enPassantHorizontalPinPerft() {
        val state = BoardState.fromFen("8/2p5/3p4/KP5r/1R3p1k/8/4P1P1/8 w - - 0 1")
        assertEquals(14L, MoveGen.perft(state, 1))
        assertEquals(191L, MoveGen.perft(state, 2))
        assertEquals(2_812L, MoveGen.perft(state, 3))
    }

    @Test
    fun promotionAndEnPassantPerft() {
        val state = BoardState.fromFen("r3k2r/Pppp1ppp/1b3nbN/nP6/BBP1P3/q4N2/Pp1P2PP/R2Q1RK1 w kq - 0 1")
        assertEquals(6L, MoveGen.perft(state, 1))
        assertEquals(264L, MoveGen.perft(state, 2))
        assertEquals(9_467L, MoveGen.perft(state, 3))
    }

    @Test
    fun fenRoundTripAndRetiStudy() {
        val fens = listOf(
            BoardState.INITIAL_FEN,
            BoardState.RETI_1921_STUDY_FEN,
            "r3k2r/p1ppqpb1/bn2pnp1/3PN3/1p2P3/2N2Q1p/PPPBBPPP/R3K2R w KQkq - 0 1",
            "rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq e6 0 2",
        )
        for (fen in fens) {
            assertEquals(fen, BoardState.fromFen(fen).toFen())
        }
        val reti = BoardState.RETI_1921_STUDY
        assertEquals(Piece(Side.WHITE, PieceType.KING), reti.pieceAt(Squares.H8))
        assertEquals(Piece(Side.WHITE, PieceType.PAWN), reti.pieceAt(Squares.parse("c6")))
        assertEquals(Piece(Side.BLACK, PieceType.KING), reti.pieceAt(Squares.parse("a6")))
        assertEquals(Piece(Side.BLACK, PieceType.PAWN), reti.pieceAt(Squares.parse("h5")))
    }

    @Test
    fun foolsMateAndSanFormatting() {
        var state = BoardState.INITIAL
        val ucis = listOf("f2f3", "e7e5", "g2g4", "d8h4")
        val sans = mutableListOf<String>()
        for (uci in ucis) {
            val move = MoveGen.parseUci(state, uci)
            assertNotNull("Expected legal move $uci", move)
            sans.add(MoveGen.toSan(state, move!!))
            state = MoveGen.applyMove(state, move)
        }
        assertEquals(listOf("f3", "e5", "g4", "Qh4#"), sans)
        assertEquals(GameOutcome.BLACK_WINS_CHECKMATE, GameRules.evaluateOutcome(state))
    }

    @Test
    fun stalemateAndInsufficientMaterialDetection() {
        val stalemate = BoardState.fromFen("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1")
        assertEquals(GameOutcome.DRAW_STALEMATE, GameRules.evaluateOutcome(stalemate))

        assertTrue(GameRules.isInsufficientMaterial(BoardState.fromFen("8/8/4k3/8/8/3K4/8/8 w - - 0 1")))
        assertTrue(GameRules.isInsufficientMaterial(BoardState.fromFen("8/8/4k3/8/3N4/3K4/8/8 w - - 0 1")))
        // Same-color bishops: insufficient
        assertTrue(GameRules.isInsufficientMaterial(BoardState.fromFen("8/8/4k3/2b5/3B4/3K4/8/8 w - - 0 1")))
        // Opposite-color bishops: sufficient (mate is legally constructible)
        assertFalse(GameRules.isInsufficientMaterial(BoardState.fromFen("8/8/4k3/3b4/3B4/3K4/8/8 w - - 0 1")))
    }

    @Test
    fun openingBookIdentifiesRetiAndSicilian() {
        val reti = OpeningBook.identify(listOf("g1f3", "d7d5", "c2c4"))
        assertNotNull(reti)
        assertEquals("Réti Opening · Classical", reti!!.name)

        val najdorf = OpeningBook.identify(
            listOf("e2e4", "c7c5", "g1f3", "d7d6", "d2d4", "c5d4", "f3d4", "g8f6", "b1c3", "a7a6"),
        )
        assertNotNull(najdorf)
        assertEquals("Sicilian · Najdorf", najdorf!!.name)
    }

    @Test
    fun materialBalanceTracksCapturedPieces() {
        // White up a knight and pawn after capturing Black's knight + pawn
        val state = BoardState.fromFen("r1bqkbnr/pppp1ppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1")
        val balance = GameRules.materialBalance(state)
        assertEquals(4, balance.whiteAdvantage)
        assertEquals(listOf(PieceType.KNIGHT, PieceType.PAWN), balance.capturedByWhite)
        assertTrue(balance.capturedByBlack.isEmpty())
    }
}
