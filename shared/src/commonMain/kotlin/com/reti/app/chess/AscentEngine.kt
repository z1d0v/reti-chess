package com.reti.app.chess

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Elo ladder & move-quality estimator for **Ascent**.
 *
 * Combines two transparent signals:
 * 1. **Run Elo** — grounded in actual wins/draws/losses against the ladder rungs climbed.
 * 2. **Play Quality Elo & Accuracy %** — derived offline from centipawn loss across every human move.
 */
object AscentEngine {

    const val BASE_START_ELO = 600
    const val MIN_ELO = 400
    const val MAX_RUNG_ELO = 2400

    /** Offers a warm-start floor (~300 below personal best) once the player reaches 1100+. */
    fun resumeFloorFor(record: AscentRecord): Int? {
        if (record.bestRunElo < 1100) return null
        val stepped = ((record.bestRunElo - 300) / 100) * 100
        return stepped.coerceIn(800, 1600)
    }

    /** Creates a brand-new Ascent run starting at [startElo]. */
    fun createRun(
        id: String,
        startElo: Int = BASE_START_ELO,
        clockPreset: ClockPreset = ClockPreset.UNTIMED,
    ): AscentRunState {
        val clampedStart = startElo.coerceIn(BASE_START_ELO, 1800)
        return AscentRunState(
            id = id,
            startElo = clampedStart,
            currentRungElo = clampedStart,
            nextHumanSide = Side.WHITE,
            clockPreset = clockPreset,
        )
    }

    /** Lichess-style per-move accuracy curve (0 cp loss -> 100%, 50 cp -> ~80%, 250 cp -> ~32%). */
    fun moveAccuracyFromCpLoss(cpLoss: Int): Double {
        val c = cpLoss.coerceAtLeast(0).toDouble()
        return (103.1668 * exp(-0.004354 * c) - 3.1669).coerceIn(0.0, 100.0)
    }

    /** Summarizes a list of per-move centipawn losses into `(accuracyPercent, avgCpLoss)`. */
    fun computeGameAccuracy(cpLosses: List<Int>): Pair<Int, Int> {
        if (cpLosses.isEmpty()) return 0 to 0
        var accSum = 0.0
        var cpSum = 0L
        for (loss in cpLosses) {
            val clamped = loss.coerceAtLeast(0)
            accSum += moveAccuracyFromCpLoss(clamped)
            cpSum += clamped
        }
        val acc = (accSum / cpLosses.size).roundToInt().coerceIn(0, 100)
        val avgCp = (cpSum.toDouble() / cpLosses.size).roundToInt().coerceAtLeast(0)
        return acc to avgCp
    }

    /** Dominant wins below 1800 leap +200 Elo so stronger players reach real tests quickly. */
    fun nextRungAfterWin(currentElo: Int, moveCount: Int, accuracyPercent: Int): Int {
        val dominant = (accuracyPercent >= 82 || (moveCount in 1..25)) && currentElo < 1800
        val step = if (dominant) 200 else 100
        return (currentElo + step).coerceAtMost(MAX_RUNG_ELO)
    }

    /** Draws keep the streak alive with a +50 Elo half-step. */
    fun nextRungAfterDraw(currentElo: Int): Int =
        (currentElo + 50).coerceAtMost(MAX_RUNG_ELO)

    /**
     * Computes the honest win/draw/loss **Run Elo** from all completed rungs in the climb.
     * Uses damped FIDE performance rating anchored cleanly to the highest rung beaten or drawn.
     */
    fun computeRunElo(startElo: Int, entries: List<AscentRungEntry>): Int {
        if (entries.isEmpty()) return startElo
        val wins = entries.count { it.result == AscentGameResult.WIN }
        val draws = entries.count { it.result == AscentGameResult.DRAW }
        if (wins == 0 && draws == 0) {
            return (entries.first().opponentElo - 150).coerceAtLeast(MIN_ELO)
        }

        val avgOpp = entries.map { it.opponentElo }.average()
        val points = wins + draws * 0.5
        // Smooth prior (0.5 / 1.0) prevents 1-game samples from blowing up ±800
        val dampedP = ((points + 0.5) / (entries.size + 1.0)).coerceIn(0.05, 0.95)
        val fideDp = -400.0 * ln((1.0 - dampedP) / dampedP) / ln(10.0)
        val perfElo = avgOpp + fideDp

        val highestWin = entries.filter { it.result == AscentGameResult.WIN }.maxOfOrNull { it.opponentElo } ?: 0
        val highestDraw = entries.filter { it.result == AscentGameResult.DRAW }.maxOfOrNull { it.opponentElo } ?: 0
        val highestOpp = entries.maxOf { it.opponentElo }

        val ladderAnchor = when {
            highestWin >= MAX_RUNG_ELO -> MAX_RUNG_ELO + 100
            highestDraw >= highestWin && highestDraw > 0 -> highestDraw
            highestWin > 0 -> highestWin + 50
            else -> (startElo - 150).coerceAtLeast(MIN_ELO)
        }

        val raw = max(ladderAnchor.toDouble(), perfElo).coerceIn(MIN_ELO.toDouble(), (highestOpp + 150).toDouble())
        return roundToNearest5(raw)
    }

    /**
     * Computes **Play Quality Elo** from run-wide move accuracy blended with the run's competitive context.
     * Rewards crisp tactics and penalizes blunders even in a hard-fought final loss.
     */
    fun computePlayQualityElo(runElo: Int, accuracyPercent: Int, totalMeasuredMoves: Int): Int {
        if (totalMeasuredMoves <= 0) return runElo
        val acc = accuracyPercent.coerceIn(0, 100).toDouble()
        val accuracyElo = (450.0 + (acc - 35.0) * 28.0).coerceIn(450.0, 2350.0)
        val contextualElo = runElo + (acc - 75.0) * 12.0
        val blended = (accuracyElo * 0.45 + contextualElo * 0.55).coerceIn(MIN_ELO.toDouble(), 2450.0)
        return roundToNearest5(blended)
    }

    /** Maps a terminal [GameOutcome] for [humanSide] into a rung result and updates run + persistent record. */
    fun recordRungOutcome(
        run: AscentRunState,
        outcome: GameOutcome,
        humanSide: Side,
        moveCount: Int,
        humanCpLosses: List<Int>,
        previousRecord: AscentRecord,
    ): Pair<AscentRunState, AscentRecord> {
        if (run.isFinished || !outcome.isOver) return run to previousRecord

        val result = when (outcome) {
            GameOutcome.WHITE_WINS_CHECKMATE,
            GameOutcome.WHITE_WINS_TIME,
            GameOutcome.WHITE_WINS_RESIGNATION ->
                if (humanSide == Side.WHITE) AscentGameResult.WIN else AscentGameResult.LOSS
            GameOutcome.BLACK_WINS_CHECKMATE,
            GameOutcome.BLACK_WINS_TIME,
            GameOutcome.BLACK_WINS_RESIGNATION ->
                if (humanSide == Side.BLACK) AscentGameResult.WIN else AscentGameResult.LOSS
            else -> AscentGameResult.DRAW
        }

        val (accuracy, avgCp) = computeGameAccuracy(humanCpLosses)
        val summary = outcome.subtitle().removePrefix("By ").replaceFirstChar { it.uppercaseChar() }
        val entry = AscentRungEntry(
            rungNumber = run.entries.size + 1,
            opponentElo = run.currentRungElo,
            humanSide = humanSide,
            result = result,
            moveCount = moveCount,
            accuracyPercent = accuracy,
            avgCpLoss = avgCp,
            measuredMoves = humanCpLosses.size,
            summary = summary,
        )
        val updatedEntries = run.entries + entry

        val conqueredSummit = result == AscentGameResult.WIN && run.currentRungElo >= MAX_RUNG_ELO
        val runEnded = result == AscentGameResult.LOSS || conqueredSummit

        if (!runEnded) {
            val nextElo = if (result == AscentGameResult.WIN) {
                nextRungAfterWin(run.currentRungElo, moveCount, accuracy)
            } else {
                nextRungAfterDraw(run.currentRungElo)
            }
            val nextRun = run.copy(
                currentRungElo = nextElo,
                nextHumanSide = humanSide.opposite(),
                entries = updatedEntries,
            )
            return nextRun to previousRecord
        }

        // Run finished! Calculate final Run Elo, Play Quality Elo, and update persistent Personal Best record.
        val finalRunElo = computeRunElo(run.startElo, updatedEntries)
        val tempRun = run.copy(entries = updatedEntries)
        val finalAccuracy = tempRun.aggregateAccuracyPercent
        val finalPlayElo = computePlayQualityElo(finalRunElo, finalAccuracy, tempRun.totalMeasuredMoves)

        val isNewBest = finalRunElo > previousRecord.bestRunElo && (tempRun.wins > 0 || tempRun.draws > 0)
        val finishedRun = tempRun.copy(
            isFinished = true,
            finalRunElo = finalRunElo,
            finalPlayQualityElo = finalPlayElo,
            finalAccuracyPercent = finalAccuracy,
            isNewRecord = isNewBest,
        )
        val updatedRecord = AscentRecord(
            bestRunElo = max(previousRecord.bestRunElo, finalRunElo),
            bestPlayElo = max(previousRecord.bestPlayElo, finalPlayElo),
            bestStreak = max(previousRecord.bestStreak, finishedRun.streakCount),
            bestAccuracy = if (finishedRun.totalMeasuredMoves > 0) max(previousRecord.bestAccuracy, finalAccuracy) else previousRecord.bestAccuracy,
            highestBotBeaten = max(previousRecord.highestBotBeaten, finishedRun.highestBotBeaten),
            totalRuns = previousRecord.totalRuns + 1,
        )
        return finishedRun to updatedRecord
    }

    /** Maps a continuous Elo rung to its closest classical [Difficulty] label for legacy fallback metadata. */
    fun closestDifficulty(elo: Int): Difficulty = when {
        elo < 800 -> Difficulty.SPROUT
        elo < 1200 -> Difficulty.CASUAL
        elo < 1600 -> Difficulty.CLUB
        elo < 2000 -> Difficulty.STRONG
        else -> Difficulty.MASTER
    }

    private fun roundToNearest5(value: Double): Int = ((value / 5.0).roundToInt()) * 5
}
