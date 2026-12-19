package com.reti.app.chess

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PuzzleCatalogTest {

    @Test
    fun allPuzzlesHaveValidFensLegalSolutionsAndAccurateMateFlags() {
        assertEquals(20, PuzzleCatalog.ALL.size)
        val ids = PuzzleCatalog.ALL.map { it.id }.toSet()
        assertEquals(PuzzleCatalog.ALL.size, ids.size, "Every puzzle must have a unique ID")

        for (puzzle in PuzzleCatalog.ALL) {
            assertTrue(
                puzzle.solutionUcis.isNotEmpty() && puzzle.solutionUcis.size % 2 == 1,
                "Puzzle ${puzzle.id} must have an odd number of solution plies (player starts & finishes)",
            )

            var state = BoardState.fromFen(puzzle.fen)
            assertEquals(state.turn, puzzle.playerSide, "playerSide matches FEN side to move for ${puzzle.id}")

            for ((idx, uci) in puzzle.solutionUcis.withIndex()) {
                val move = MoveGen.parseUci(state, uci)
                assertNotNull(
                    move,
                    "Puzzle ${puzzle.id} ply $idx ($uci) must be legal from FEN ${state.toFen()}",
                )
                state = MoveGen.applyMove(state, move)
            }

            val outcome = GameRules.evaluateOutcome(state)
            if (puzzle.expectMate) {
                val expected = if (puzzle.playerSide == Side.WHITE) {
                    GameOutcome.WHITE_WINS_CHECKMATE
                } else {
                    GameOutcome.BLACK_WINS_CHECKMATE
                }
                assertEquals(
                    expected,
                    outcome,
                    "Puzzle ${puzzle.id} expected checkmate at end of solution, got $outcome",
                )
            } else {
                assertTrue(
                    !outcome.isOver,
                    "Non-mate puzzle ${puzzle.id} should remain in progress after tactical finish, got $outcome",
                )
            }

            assertTrue(puzzle.prompt.length in 20..120, "Puzzle ${puzzle.id} prompt should be concise")
            assertTrue(puzzle.solvedNote.length in 40..175, "Puzzle ${puzzle.id} solvedNote should be rich & balanced")
        }
    }

    @Test
    fun nextUnsolvedAdvancesCleanlyAndWrapsAround() {
        val first = PuzzleCatalog.nextUnsolved(emptySet())
        assertEquals(PuzzleCatalog.ALL.first().id, first.id)

        val second = PuzzleCatalog.nextUnsolved(setOf(first.id))
        assertEquals(PuzzleCatalog.ALL[1].id, second.id)

        val study = PuzzleCatalog.nextUnsolved(emptySet(), tier = PuzzleTier.STUDY)
        assertEquals(PuzzleTier.STUDY, study.tier)
    }
}
