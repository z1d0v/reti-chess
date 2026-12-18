package com.reti.app.chess

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuzzleCatalogTest {

    @Test
    fun allPuzzlesHaveValidFensLegalSolutionsAndAccurateMateFlags() {
        assertEquals(20, PuzzleCatalog.ALL.size)
        val ids = PuzzleCatalog.ALL.map { it.id }.toSet()
        assertEquals("Every puzzle must have a unique ID", PuzzleCatalog.ALL.size, ids.size)

        for (puzzle in PuzzleCatalog.ALL) {
            assertTrue(
                "Puzzle ${puzzle.id} must have an odd number of solution plies (player starts & finishes)",
                puzzle.solutionUcis.isNotEmpty() && puzzle.solutionUcis.size % 2 == 1,
            )

            var state = BoardState.fromFen(puzzle.fen)
            assertEquals("playerSide matches FEN side to move for ${puzzle.id}", state.turn, puzzle.playerSide)

            for ((idx, uci) in puzzle.solutionUcis.withIndex()) {
                val move = MoveGen.parseUci(state, uci)
                assertNotNull(
                    "Puzzle ${puzzle.id} ply $idx ($uci) must be legal from FEN ${state.toFen()}",
                    move,
                )
                state = MoveGen.applyMove(state, move!!)
            }

            val outcome = GameRules.evaluateOutcome(state)
            if (puzzle.expectMate) {
                val expected = if (puzzle.playerSide == Side.WHITE) {
                    GameOutcome.WHITE_WINS_CHECKMATE
                } else {
                    GameOutcome.BLACK_WINS_CHECKMATE
                }
                assertEquals(
                    "Puzzle ${puzzle.id} expected checkmate at end of solution, got $outcome",
                    expected,
                    outcome,
                )
            } else {
                assertTrue(
                    "Non-mate puzzle ${puzzle.id} should remain in progress after tactical finish, got $outcome",
                    !outcome.isOver,
                )
            }

            assertTrue("Puzzle ${puzzle.id} prompt should be concise", puzzle.prompt.length in 20..120)
            assertTrue("Puzzle ${puzzle.id} solvedNote should be rich & balanced", puzzle.solvedNote.length in 40..175)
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
