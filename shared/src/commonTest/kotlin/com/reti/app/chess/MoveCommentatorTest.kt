package com.reti.app.chess

import kotlin.test.Test
import kotlin.test.assertTrue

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
        assertTrue(c1.contains("Réti Opening", ignoreCase = true), "Expected Réti Opening insight, got: $c1")

        val s1 = MoveGen.applyMove(BoardState.INITIAL, MoveGen.parseUci(BoardState.INITIAL, "d2d4")!!)
        val s2 = MoveGen.applyMove(s1, MoveGen.parseUci(s1, "d7d5")!!)
        val c2 = commentFor(s2.toFen(), "c2c4", listOf("d2d4", "d7d5"), BoardState.INITIAL_FEN)
        assertTrue(c2.contains("Queen's Gambit", ignoreCase = true), "Expected Queen's Gambit insight, got: $c2")
    }

    @Test
    fun detectsRoyalForkAndAbsolutePinAndDiscoveredCheck() {
        val fork = commentFor("4k3/8/8/1N1q4/8/8/8/4K3 w - - 0 1", "b5c7")
        assertTrue(fork.contains("fork", ignoreCase = true), "Expected royal fork commentary, got: $fork")

        val pin = commentFor("4k3/8/2n5/8/2B5/8/8/4K3 w - - 0 1", "c4b5")
        assertTrue(pin.contains("pin", ignoreCase = true), "Expected pin commentary, got: $pin")

        val disc = commentFor("4k3/8/8/8/4N3/8/8/4R1K1 w - - 0 1", "e4c5")
        assertTrue(disc.contains("Discovered check", ignoreCase = true), "Expected discovered check commentary, got: $disc")
    }

    @Test
    fun detectsBackRankMateAndBlunderWithRefutation() {
        val mate = commentFor("6k1/5ppp/8/8/8/8/8/4R1K1 w - - 0 1", "e1e8")
        assertTrue(mate.contains("Back-rank checkmate", ignoreCase = true), "Expected back-rank mate commentary, got: $mate")

        val blunder = commentFor("3rk3/8/8/8/8/8/3Q4/4K3 w - - 0 1", "d2d4")
        assertTrue(
            blunder.contains("d4", ignoreCase = true) && (blunder.contains("slip", ignoreCase = true) || blunder.contains("Rxd4", ignoreCase = true)),
            "Expected blunder/slip commentary with refutation, got: $blunder",
        )
    }

    @Test
    fun detectsReti1921StudyDiagonalWalk() {
        val comment = commentFor(
            fen = BoardState.RETI_1921_STUDY_FEN,
            uci = "h8g7",
            historyBefore = emptyList(),
            initialFen = BoardState.RETI_1921_STUDY_FEN,
        )
        assertTrue(comment.contains("diagonal", ignoreCase = true), "Expected 1921 Réti Study diagonal commentary, got: $comment")
    }

    @Test
    fun explainHintProvidesStrategicAndTacticalExplanations() {
        val mateBoard = BoardState.fromFen("6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1")
        val mateMove = MoveGen.parseUci(mateBoard, "d1d8")!!
        val mateHint = MoveCommentator.explainHint(mateBoard, mateMove, MoveGen.toSan(mateBoard, mateMove), emptyList(), mateBoard.toFen())
        assertTrue(mateHint.contains("checkmate", ignoreCase = true), "Expected checkmate coaching hint, got: $mateHint")

        val forkBoard = BoardState.fromFen("4k3/8/8/1N1q4/8/8/8/4K3 w - - 0 1")
        val forkMove = MoveGen.parseUci(forkBoard, "b5c7")!!
        val forkHint = MoveCommentator.explainHint(forkBoard, forkMove, MoveGen.toSan(forkBoard, forkMove), emptyList(), forkBoard.toFen())
        assertTrue(forkHint.contains("royal fork", ignoreCase = true), "Expected royal fork coaching hint, got: $forkHint")

        val castleBoard = BoardState.fromFen("r1bqk2r/pppp1ppp/2n2n2/2b1p3/2B1P3/5N2/PPPP1PPP/RNBQK2R w KQkq - 4 4")
        val castleMove = MoveGen.parseUci(castleBoard, "e1g1")!!
        val castleHint = MoveCommentator.explainHint(castleBoard, castleMove, MoveGen.toSan(castleBoard, castleMove), emptyList(), castleBoard.toFen())
        assertTrue(
            castleHint.contains("O-O") && castleHint.contains("king", ignoreCase = true),
            "Expected castling strategic hint, got: $castleHint",
        )
    }
}
