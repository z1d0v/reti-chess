package com.reti.app.data

import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetId

/** Play mode for a game. Undo is strictly disabled in both local 2-player modes. */
enum class GameMode(
    val id: String,
    val label: String,
    val subtitle: String,
) {
    VS_COMPUTER("computer", "Computer", "Play against built-in or Maia-3 AI"),
    PASS_AND_PLAY("pass_and_play", "Pass & play", "Auto-flips board on each turn · no undo"),
    TABLETOP("tabletop", "Tabletop", "Face-to-face across the device · no undo");

    val isTwoPlayer: Boolean get() = this != VS_COMPUTER
    val allowsUndo: Boolean get() = this == VS_COMPUTER

    companion object {
        fun fromId(id: String?): GameMode = entries.firstOrNull { it.id == id } ?: VS_COMPUTER
    }
}

/** Side choice when starting a game vs Computer. */
enum class SidePreference(val label: String) {
    WHITE("White"),
    RANDOM("Random"),
    BLACK("Black");

    fun resolve(randomWhite: Boolean): Side = when (this) {
        WHITE -> Side.WHITE
        BLACK -> Side.BLACK
        RANDOM -> if (randomWhite) Side.WHITE else Side.BLACK
    }
}

/** Optional game clock presets. */
enum class ClockPreset(
    val id: String,
    val label: String,
    val initialMs: Long,
    val incrementMs: Long,
) {
    UNTIMED("untimed", "Untimed", 0L, 0L),
    BLITZ_3_2("3+2", "3+2", 3 * 60_000L, 2_000L),
    BLITZ_5_0("5+0", "5+0", 5 * 60_000L, 0L),
    RAPID_10_0("10+0", "10+0", 10 * 60_000L, 0L),
    RAPID_15_10("15+10", "15+10", 15 * 60_000L, 10_000L);

    val isTimed: Boolean get() = initialMs > 0L

    companion object {
        fun fromId(id: String?): ClockPreset = entries.firstOrNull { it.id == id } ?: UNTIMED
    }
}

/** Persistent user preferences. */
data class RetiSettings(
    val activeSet: ChessSetId = ChessSetId.MODERN,
    val engineKind: EngineKind = EngineKind.KOTLIN,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showCoordinates: Boolean = true,
    val showLegalHints: Boolean = true,
    val moveCommentary: Boolean = true,
    val coachingHints: Boolean = false,
    val zenMode: Boolean = false,
    val matchAppIcon: Boolean = true,
)

/** Snapshot persisted after every ply so closing Reti never loses a game. */
data class SavedGameSnapshot(
    val initialFen: String,
    val uciMoves: List<String>,
    val mode: GameMode,
    val humanSide: Side,
    val difficulty: Difficulty,
    val clockPreset: ClockPreset,
    val whiteTimeMs: Long,
    val blackTimeMs: Long,
    val studyLabel: String? = null,
    val timedOutWinner: Side? = null,
    val resignedWinner: Side? = null,
    val tournamentMatchId: String? = null,
)
