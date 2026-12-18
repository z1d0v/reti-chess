package com.reti.app.chess

import org.junit.Assert.assertTrue
import org.junit.Test

class MoveCommentatorTest {

    private fun commentFor(fen: String, uci: String, historyBefore: List<String> = emptyList(), initialFen: String = fen): String {
        val before = BoardState.fromFen(fen)
        val move = MoveGen.parseUci(before, uci)!!
        val san = MoveGen.toSan(before, move)
        val after = MoveGen.applyMove(before, move)
        val outcome = GameRules.evaluateOutcome(after)
        return MoveCommentator.commentOnMove(
            before = before,
            move = move,
            after = after,
            san = san,
            playedUciMoves = historyBefore + uci,
            initialFen = initialFen,
            outcome = outcome,
        )
    }

    @Test
    fun richOpeningCommentaryTriggersForRetiAndQueensGambit() {
        val c1 = commentFor(BoardState.INITIAL_FEN, "g1f3", emptyList(), BoardState.INITIAL_FEN)
        assertTrue("Expected Réti Opening insight, got: $c1", c1.contains("Réti Opening", ignoreCase = true))

        val s1 = MoveGen.applyMove(BoardState.INITIAL, MoveGen.parseUci(BoardState.INITIAL, "d2d4")!!)
        val s2 = MoveGen.applyMove(s1, MoveGen.parseUci(s1, "d7d5")!!)
        val c2 = commentFor(s2.toFen(), "c2c4", listOf("d2d4", "d7d5"), BoardState.INITIAL_FEN)
        assertTrue("Expected Queen's Gambit insight, got: $c2", c2.contains("Queen's Gambit", ignoreCase = true))
    }

    @Test
    fun detectsRoyalForkAndAbsolutePinAndDiscoveredCheck() {
        // Royal fork: White knight from b5 jumps to c7 forking Black King on e8 and Queen on d5
        val fork = commentFor("4k3/8/8/1N1q4/8/8/8/4K3 w - - 0 1", "b5c7")
        assertTrue("Expected royal fork commentary, got: $fork", fork.contains("fork", ignoreCase = true))

        // Absolute pin: White bishop moves to b5 pinning Black knight on c6 against Black king on e8
        val pin = commentFor("4k3/8/2n5/8/2B5/8/8/4K3 w - - 0 1", "c4b5")
        assertTrue("Expected pin commentary, got: $pin", pin.contains("pin", ignoreCase = true))

        // Discovered check: White rook on e1 behind White knight on e4; knight moves to c5 revealing check!
        val disc = commentFor("4k3/8/8/8/4N3/8/8/4R1K1 w - - 0 1", "e4c5")
        assertTrue("Expected discovered check commentary, got: $disc", disc.contains("Discovered check", ignoreCase = true))
    }

    @Test
    fun detectsBackRankMateAndBlunderWithRefutation() {
        // Back-rank checkmate: Re8#
        val mate = commentFor("6k1/5ppp/8/8/8/8/8/4R1K1 w - - 0 1", "e1e8")
        assertTrue("Expected back-rank mate commentary, got: $mate", mate.contains("Back-rank checkmate", ignoreCase = true))

        // Blunder: White hangs the Queen onto d4 where Black's Knight on f5 or Rook on d8 immediately takes it
        val blunder = commentFor("3rk3/8/8/8/8/8/3Q4/4K3 w - - 0 1", "d2d4")
        assertTrue("Expected blunder/slip commentary with refutation, got: $blunder", blunder.contains("d4", ignoreCase = true) && (blunder.contains("slip", ignoreCase = true) || blunder.contains("Rxd4", ignoreCase = true)))
    }

    @Test
    fun detectsReti1921StudyDiagonalWalk() {
        val comment = commentFor(
            fen = BoardState.RETI_1921_STUDY_FEN,
            uci = "h8g7",
            historyBefore = emptyList(),
            initialFen = BoardState.RETI_1921_STUDY_FEN,
        )
        assertTrue("Expected 1921 Réti Study diagonal commentary, got: $comment", comment.contains("diagonal", ignoreCase = true))
    }

    @Test
    fun explainHintProvidesStrategicAndTacticalExplanations() {
        // Checkmate hint
        val mateBoard = BoardState.fromFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")
        val mateMove = MoveGen.parseUci(mateBoard, "d1d8")!!
        val mateHint = MoveCommentator.explainHint(mateBoard, mateMove, MoveGen.toSan(mateBoard, mateMove), emptyList(), mateBoard.toFen())
        assertTrue("Expected checkmate coaching hint, got: $mateHint", mateHint.contains("checkmate", ignoreCase = true))

        // Royal fork hint
        val forkBoard = BoardState.fromFen("4k3/8/8/1N1q4/8/8/8/4K3 w - - 0 1")
        val forkMove = MoveGen.parseUci(forkBoard, "b5c7")!!
        val forkHint = MoveCommentator.explainHint(forkBoard, forkMove, MoveGen.toSan(forkBoard, forkMove), emptyList(), forkBoard.toFen())
        assertTrue("Expected royal fork coaching hint, got: $forkHint", forkHint.contains("royal fork", ignoreCase = true))

        // Castling strategic hint
        val castleBoard = BoardState.fromFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")
        val castleMove = MoveGen.parseUci(castleBoard, "e1g1")!!
        val castleHint = MoveCommentator.explainHint(castleBoard, castleMove, MoveGen.toSan(castleBoard, castleMove), emptyList(), castleBoard.toFen())
        assertTrue("Expected castling strategic hint, got: $castleHint", castleHint.contains("O-O") && castleHint.contains("king", ignoreCase = true))
    }
}
