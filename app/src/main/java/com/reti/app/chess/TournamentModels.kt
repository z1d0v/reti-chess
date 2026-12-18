package com.reti.app.chess

import com.reti.app.data.ClockPreset
import com.reti.app.data.GameMode

/** Supported local tournament formats. */
enum class TournamentFormat(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    ROUND_ROBIN("round_robin", "Round robin", "Everyone plays everyone once"),
    DOUBLE_ROUND_ROBIN("double_round_robin", "Double RR", "Play each opponent as White and Black"),
    KNOCKOUT("knockout", "Knockout", "Elimination bracket (4 or 8 players)");

    companion object {
        fun fromId(id: String?): TournamentFormat =
            entries.firstOrNull { it.id == id } ?: ROUND_ROBIN
    }
}

/** A participant in a local tournament (either a local human or a computer tier). */
data class TournamentPlayer(
    val id: String,
    val name: String,
    val isHuman: Boolean,
    val difficulty: Difficulty? = null,
)

enum class MatchStatus {
    PENDING,
    PLAYING,
    COMPLETED,
}

enum class MatchResult(val scoreLabel: String) {
    WHITE_WIN("1–0"),
    BLACK_WIN("0–1"),
    DRAW("½–½"),
}

/** A single scheduled, live, or completed tournament pairing. */
data class TournamentMatch(
    val id: String,
    val round: Int,
    val bracketSlot: Int = 0,
    val whiteId: String,
    val blackId: String,
    val status: MatchStatus = MatchStatus.PENDING,
    val result: MatchResult? = null,
    val moveCount: Int = 0,
    val summary: String? = null,
    val isTiebreak: Boolean = false,
) {
    fun winnerId(): String? = when (result) {
        MatchResult.WHITE_WIN -> whiteId
        MatchResult.BLACK_WIN -> blackId
        else -> null
    }
}

/** Calculated standings row using FIDE points (1 / ½ / 0) and Sonneborn-Berger tiebreak. */
data class StandingRow(
    val rank: Int,
    val player: TournamentPlayer,
    val played: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    /** Stored as 2× points (win=2, draw=1) for exact integer arithmetic. */
    val halfPoints: Int,
    /** 4× Sonneborn-Berger score for exact tiebreaking without floating-point drift. */
    val sonnebornBergerQuarter: Int,
) {
    fun formattedPoints(): String {
        val whole = halfPoints / 2
        return if (halfPoints % 2 == 1) "$whole½" else "$whole"
    }
}

/** Complete persistent state of an active or finished local tournament. */
data class TournamentState(
    val id: String,
    val format: TournamentFormat,
    val clockPreset: ClockPreset,
    val twoPlayerMode: GameMode,
    val players: List<TournamentPlayer>,
    val matches: List<TournamentMatch>,
    val activeMatchId: String? = null,
    val championId: String? = null,
    val isFinished: Boolean = false,
) {
    fun playerById(id: String): TournamentPlayer? = players.firstOrNull { it.id == id }

    fun isBotVsBot(match: TournamentMatch): Boolean {
        val w = playerById(match.whiteId)
        val b = playerById(match.blackId)
        return w != null && b != null && !w.isHuman && !b.isHuman
    }

    fun isHumanVsHuman(match: TournamentMatch): Boolean {
        val w = playerById(match.whiteId)
        val b = playerById(match.blackId)
        return w != null && b != null && w.isHuman && b.isHuman
    }

    fun roundLabel(round: Int): String {
        if (format != TournamentFormat.KNOCKOUT) return "Round $round"
        val totalRounds = if (players.size <= 4) 2 else 3
        return when (totalRounds - round) {
            0 -> "Final"
            1 -> "Semifinals"
            else -> "Quarterfinals"
        }
    }
}
