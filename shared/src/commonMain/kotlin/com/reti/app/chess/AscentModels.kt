package com.reti.app.chess

/** Earned classical chess rank badge derived from a player's best Ascent Elo. */
enum class AscentRank(
    val label: String,
    val minElo: Int,
    val emblemPiece: PieceType,
) {
    NOVICE("Novice", 0, PieceType.PAWN),
    APPRENTICE("Apprentice", 800, PieceType.KNIGHT),
    CLUB("Club", 1100, PieceType.BISHOP),
    CANDIDATE("Candidate", 1400, PieceType.ROOK),
    MASTER("Master", 1700, PieceType.QUEEN),
    GRANDMASTER("Grandmaster", 2000, PieceType.KING);

    companion object {
        fun forElo(elo: Int): AscentRank =
            entries.lastOrNull { elo >= it.minElo } ?: NOVICE
    }
}

/** Result of a single rung played inside an Ascent run. */
enum class AscentGameResult {
    WIN,
    DRAW,
    LOSS,
}

/** Completed game record for one rung of an Ascent climb. */
data class AscentRungEntry(
    val rungNumber: Int,
    val opponentElo: Int,
    val humanSide: Side,
    val result: AscentGameResult,
    val moveCount: Int,
    val accuracyPercent: Int,
    val avgCpLoss: Int,
    val measuredMoves: Int,
    val summary: String,
)

/** Live or completed Ascent climb state (persisted locally across app launches). */
data class AscentRunState(
    val id: String,
    val startElo: Int,
    val currentRungElo: Int,
    val nextHumanSide: Side,
    val clockPreset: ClockPreset,
    val entries: List<AscentRungEntry> = emptyList(),
    val isFinished: Boolean = false,
    val finalRunElo: Int? = null,
    val finalPlayQualityElo: Int? = null,
    val finalAccuracyPercent: Int? = null,
    val isNewRecord: Boolean = false,
) {
    val wins: Int get() = entries.count { it.result == AscentGameResult.WIN }
    val draws: Int get() = entries.count { it.result == AscentGameResult.DRAW }
    val losses: Int get() = entries.count { it.result == AscentGameResult.LOSS }
    val streakCount: Int get() = wins + draws
    val highestBotBeaten: Int get() = entries.filter { it.result == AscentGameResult.WIN }.maxOfOrNull { it.opponentElo } ?: 0

    val totalMeasuredMoves: Int get() = entries.sumOf { it.measuredMoves }

    val aggregateAccuracyPercent: Int
        get() {
            val totalMoves = totalMeasuredMoves
            if (totalMoves <= 0) return 0
            val weighted = entries.sumOf { it.accuracyPercent.toLong() * it.measuredMoves.toLong() }
            return (weighted.toDouble() / totalMoves.toDouble()).toInt().coerceIn(0, 100)
        }
}

/** All-time personal best record & earned badge stored persistently across runs. */
data class AscentRecord(
    val bestRunElo: Int = 0,
    val bestPlayElo: Int = 0,
    val bestStreak: Int = 0,
    val bestAccuracy: Int = 0,
    val highestBotBeaten: Int = 0,
    val totalRuns: Int = 0,
) {
    val hasRecord: Boolean get() = totalRuns > 0 && bestRunElo > 0
    val rank: AscentRank get() = AscentRank.forElo(bestRunElo)
}
