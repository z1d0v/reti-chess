package com.reti.app.data

import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetId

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

/** Persistent user preferences. */
data class RetiSettings(
    val activeSet: ChessSetId = ChessSetId.MODERN,
    val engineKind: EngineKind = EngineKind.KOTLIN,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val tableAnimations: Boolean = true,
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
    val ascentRungElo: Int? = null,
)
