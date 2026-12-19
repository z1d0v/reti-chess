package com.reti.app.chess

import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AscentTest {

    @Test
    fun ascentRanksMapAcrossAllSixClassicalTiers() {
        assertEquals(AscentRank.NOVICE, AscentRank.forElo(0))
        assertEquals(AscentRank.NOVICE, AscentRank.forElo(795))
        assertEquals(AscentRank.APPRENTICE, AscentRank.forElo(800))
        assertEquals(AscentRank.APPRENTICE, AscentRank.forElo(1095))
        assertEquals(AscentRank.CLUB, AscentRank.forElo(1100))
        assertEquals(AscentRank.CANDIDATE, AscentRank.forElo(1400))
        assertEquals(AscentRank.MASTER, AscentRank.forElo(1700))
        assertEquals(AscentRank.GRANDMASTER, AscentRank.forElo(2000))
        assertEquals(AscentRank.GRANDMASTER, AscentRank.forElo(2450))

        // Each tier carries its distinct classical chess emblem piece
        assertEquals(
            listOf(PieceType.PAWN, PieceType.KNIGHT, PieceType.BISHOP, PieceType.ROOK, PieceType.QUEEN, PieceType.KING),
            AscentRank.entries.map { it.emblemPiece },
        )
    }

    @Test
    fun resumeFloorUnlocksAt1100AndClampsSafely() {
        assertNull(AscentEngine.resumeFloorFor(AscentRecord()))
        assertNull(AscentEngine.resumeFloorFor(AscentRecord(bestRunElo = 1095, totalRuns = 2)))
        assertEquals(800, AscentEngine.resumeFloorFor(AscentRecord(bestRunElo = 1100, totalRuns = 1)))
        assertEquals(1100, AscentEngine.resumeFloorFor(AscentRecord(bestRunElo = 1450, totalRuns = 3)))
        assertEquals(1600, AscentEngine.resumeFloorFor(AscentRecord(bestRunElo = 2100, totalRuns = 5)))
    }

    @Test
    fun suddenDeathClimbAdvancesDominantNormalDrawAlternatesColorsAndUpdatesRecord() {
        var run = AscentEngine.createRun(id = "a_climb", startElo = 600, clockPreset = ClockPreset.BLITZ_5_0)
        var record = AscentRecord()
        assertEquals(600, run.currentRungElo)
        assertEquals(Side.WHITE, run.nextHumanSide)
        assertFalse(run.isFinished)

        // Rung 1 (600, White): dominant win (clean accuracy, 22 moves) -> leap +200 to 800, switch to Black
        val step1 = AscentEngine.recordRungOutcome(
            run = run,
            outcome = GameOutcome.WHITE_WINS_CHECKMATE,
            humanSide = Side.WHITE,
            moveCount = 22,
            humanCpLosses = List(11) { 8 },
            previousRecord = record,
        )
        run = step1.first
        record = step1.second
        assertFalse(run.isFinished)
        assertEquals(800, run.currentRungElo)
        assertEquals(Side.BLACK, run.nextHumanSide)
        assertEquals(1, run.wins)
        assertEquals(0, record.totalRuns, "Record updates only when the run finishes")

        // Rung 2 (800, Black): hard-fought normal win (40 moves, lower accuracy) -> +100 to 900, switch to White
        val step2 = AscentEngine.recordRungOutcome(
            run = run,
            outcome = GameOutcome.BLACK_WINS_CHECKMATE,
            humanSide = Side.BLACK,
            moveCount = 40,
            humanCpLosses = List(20) { 85 },
            previousRecord = record,
        )
        run = step2.first
        record = step2.second
        assertFalse(run.isFinished)
        assertEquals(900, run.currentRungElo)
        assertEquals(Side.WHITE, run.nextHumanSide)
        assertEquals(2, run.wins)

        // Rung 3 (900, White): draw survives -> +50 to 950, switch to Black
        val step3 = AscentEngine.recordRungOutcome(
            run = run,
            outcome = GameOutcome.DRAW_STALEMATE,
            humanSide = Side.WHITE,
            moveCount = 48,
            humanCpLosses = List(24) { 35 },
            previousRecord = record,
        )
        run = step3.first
        record = step3.second
        assertFalse(run.isFinished)
        assertEquals(950, run.currentRungElo)
        assertEquals(Side.BLACK, run.nextHumanSide)
        assertEquals(1, run.draws)

        // Rung 4 (950, Black): sudden-death loss ends the run and saves Personal Best
        val step4 = AscentEngine.recordRungOutcome(
            run = run,
            outcome = GameOutcome.WHITE_WINS_CHECKMATE,
            humanSide = Side.BLACK,
            moveCount = 34,
            humanCpLosses = List(17) { 45 },
            previousRecord = record,
        )
        run = step4.first
        record = step4.second
        assertTrue(run.isFinished)
        assertTrue(run.isNewRecord)
        assertNotNull(run.finalRunElo)
        assertNotNull(run.finalPlayQualityElo)
        assertNotNull(run.finalAccuracyPercent)
        assertTrue(run.finalRunElo!! >= 900, "Beating 800 & drawing 900 should anchor Run Elo >= 900, got ${run.finalRunElo}")
        assertEquals(run.finalRunElo, record.bestRunElo)
        assertEquals(3, record.bestStreak)
        assertEquals(800, record.highestBotBeaten)
        assertEquals(1, record.totalRuns)
        assertEquals(AscentRank.APPRENTICE, record.rank)
    }

    @Test
    fun firstRunRungOneLossIsNotCelebratedAsNewRecord() {
        val run = AscentEngine.createRun(id = "a_fall", startElo = 600)
        val (finished, record) = AscentEngine.recordRungOutcome(
            run = run,
            outcome = GameOutcome.BLACK_WINS_CHECKMATE,
            humanSide = Side.WHITE,
            moveCount = 12,
            humanCpLosses = List(6) { 180 },
            previousRecord = AscentRecord(),
        )
        assertTrue(finished.isFinished)
        assertFalse(finished.isNewRecord, "Losing on Rung 1 with 0 wins/draws must not trigger New Record celebration")
        assertEquals(450, finished.finalRunElo)
        assertEquals(1, record.totalRuns)
        assertEquals(450, record.bestRunElo)
        assertEquals(AscentRank.NOVICE, record.rank)
    }

    @Test
    fun playQualityEloReflectsMoveAccuracyHonestly() {
        val (perfectAcc, perfectAvgCp) = AscentEngine.computeGameAccuracy(List(15) { 0 })
        assertEquals(100, perfectAcc)
        assertEquals(0, perfectAvgCp)

        val (blunderAcc, blunderAvgCp) = AscentEngine.computeGameAccuracy(List(15) { 260 })
        assertTrue(blunderAcc < 35, "Heavy blunders should produce low accuracy, got $blunderAcc")
        assertEquals(260, blunderAvgCp)

        val cleanPlayElo = AscentEngine.computePlayQualityElo(runElo = 1200, accuracyPercent = 92, totalMeasuredMoves = 30)
        val scrappyPlayElo = AscentEngine.computePlayQualityElo(runElo = 1200, accuracyPercent = 52, totalMeasuredMoves = 30)
        assertTrue(cleanPlayElo > 1300, "Clean 92% play should lift Play Quality Elo above Run Elo, got $cleanPlayElo")
        assertTrue(scrappyPlayElo < 1100, "Scrappy 52% play should pull Play Quality Elo below Run Elo, got $scrappyPlayElo")
        assertTrue(cleanPlayElo > scrappyPlayElo + 400)
    }

    @Test
    fun kotlinEngineMoveQualityProbeAndContinuousEloWorkCleanly() = runTest {
        val engine = KotlinChessEngine(Random(7))

        // Position where White has a clean Queen capture on d5 vs hanging the Queen to a pawn
        val state = BoardState.fromFen("4k3/8/8/3q4/8/2p5/3Q4/4K3 w - - 0 1")
        val captureQueen = MoveGen.parseUci(state, "d2d5")
        val hangQueen = MoveGen.parseUci(state, "d2d3")
        assertNotNull(captureQueen)
        assertNotNull(hangQueen)

        val goodCpLoss = engine.evaluateMoveCentipawnLoss(state, captureQueen)
        val blunderCpLoss = engine.evaluateMoveCentipawnLoss(state, hangQueen)
        assertTrue(goodCpLoss <= 40, "Capturing the free Queen should have near-zero cp loss, got $goodCpLoss")
        assertTrue(blunderCpLoss >= 400, "Hanging the Queen should register a major cp loss, got $blunderCpLoss")

        // Continuous Elo override must return legal moves across the Ascent ladder
        for (targetElo in listOf(600, 950, 1350, 1750, 2200)) {
            val move = engine.chooseMove(
                state = BoardState.INITIAL,
                playedUciMoves = emptyList(),
                initialFen = BoardState.INITIAL_FEN,
                difficulty = AscentEngine.closestDifficulty(targetElo),
                positionHistoryHashes = emptySet(),
                targetEloOverride = targetElo,
            )
            assertNotNull(move, "Expected a legal opening move at Elo $targetElo")
            assertTrue(move in MoveGen.legalMoves(BoardState.INITIAL))
        }
    }

    @Test
    fun maiaTemperatureDecreasesMonotonicallyWithElo() {
        val elos = listOf(600, 800, 1000, 1200, 1400, 1600, 1800, 2000, 2200, 2400)
        val temps = elos.map { Maia3Codec.temperatureForElo(it) }
        for (i in 0 until temps.lastIndex) {
            assertTrue(
                temps[i] > temps[i + 1],
                "Expected temperature(${elos[i]})=${temps[i]} > temperature(${elos[i + 1]})=${temps[i + 1]}",
            )
        }
    }
}
