package com.reti.app.data

import com.reti.app.chess.BoardState
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.MatchResult
import com.reti.app.chess.MatchStatus
import com.reti.app.chess.Side
import com.reti.app.chess.TournamentFormat
import com.reti.app.chess.TournamentMatch
import com.reti.app.chess.TournamentPlayer
import com.reti.app.chess.TournamentState
import com.reti.app.theme.ChessSetId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Local offline persistence boundary for user settings, saved games, tournaments, and solved puzzles. */
interface GameStore {
    fun loadSettings(): RetiSettings
    fun saveSettings(settings: RetiSettings)
    fun saveGame(snapshot: SavedGameSnapshot)
    fun loadGame(): SavedGameSnapshot?
    fun saveTournament(state: TournamentState?)
    fun loadTournament(): TournamentState?
    fun loadSolvedPuzzles(): Set<String>
    fun saveSolvedPuzzles(ids: Set<String>)
}

/**
 * Shared pure-Kotlin [GameStore] implementation backed by [KeyValueStorage] and `kotlinx.serialization`.
 *
 * Uses explicit storage DTOs matching Reti's original `reti_store_v1` JSON schema (preserving `.id` vs `.name`
 * field encodings) so existing Android installs migrate transparently with zero data loss.
 */
class RetiGameStore(
    private val storage: KeyValueStorage,
) : GameStore {

    companion object {
        const val KEY_SET = "active_set"
        const val KEY_ENGINE = "engine_kind"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_COORDS = "show_coordinates"
        const val KEY_LEGAL_HINTS = "show_legal_hints"
        const val KEY_COMMENTARY = "move_commentary"
        const val KEY_COACHING_HINTS = "coaching_hints"
        const val KEY_ZEN = "zen_mode"
        const val KEY_MATCH_ICON = "match_app_icon"
        const val KEY_GAME_JSON = "saved_game_json"
        const val KEY_TOURNAMENT_JSON = "saved_tournament_json"
        const val KEY_SOLVED_PUZZLES = "solved_puzzle_ids"

        @OptIn(ExperimentalSerializationApi::class)
        private val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }

        fun encodeSnapshot(s: SavedGameSnapshot): String = json.encodeToString(
            SavedGameDto(
                initialFen = s.initialFen,
                uciMoves = s.uciMoves,
                mode = s.mode.id,
                humanSide = s.humanSide.name,
                difficulty = s.difficulty.id,
                clockPreset = s.clockPreset.id,
                whiteTimeMs = s.whiteTimeMs,
                blackTimeMs = s.blackTimeMs,
                studyLabel = s.studyLabel,
                timedOutWinner = s.timedOutWinner?.name,
                resignedWinner = s.resignedWinner?.name,
                tournamentMatchId = s.tournamentMatchId,
            ),
        )

        fun decodeSnapshot(raw: String): SavedGameSnapshot {
            val dto = json.decodeFromString<SavedGameDto>(raw)
            val human = runCatching { Side.valueOf(dto.humanSide) }.getOrDefault(Side.WHITE)
            val timedWinner = dto.timedOutWinner?.takeIf { it.isNotEmpty() }?.let {
                runCatching { Side.valueOf(it) }.getOrNull()
            }
            val resignedWinner = dto.resignedWinner?.takeIf { it.isNotEmpty() }?.let {
                runCatching { Side.valueOf(it) }.getOrNull()
            }
            return SavedGameSnapshot(
                initialFen = dto.initialFen.ifEmpty { BoardState.INITIAL_FEN },
                uciMoves = dto.uciMoves,
                mode = GameMode.fromId(dto.mode),
                humanSide = human,
                difficulty = Difficulty.fromId(dto.difficulty),
                clockPreset = ClockPreset.fromId(dto.clockPreset),
                whiteTimeMs = dto.whiteTimeMs,
                blackTimeMs = dto.blackTimeMs,
                studyLabel = dto.studyLabel?.takeIf { it.isNotEmpty() },
                timedOutWinner = timedWinner,
                resignedWinner = resignedWinner,
                tournamentMatchId = dto.tournamentMatchId?.takeIf { it.isNotEmpty() },
            )
        }

        fun encodeTournament(t: TournamentState): String = json.encodeToString(
            TournamentStateDto(
                id = t.id,
                format = t.format.id,
                clockPreset = t.clockPreset.id,
                twoPlayerMode = t.twoPlayerMode.id,
                players = t.players.map { p ->
                    TournamentPlayerDto(
                        id = p.id,
                        name = p.name,
                        isHuman = p.isHuman,
                        difficulty = p.difficulty?.id,
                    )
                },
                matches = t.matches.map { m ->
                    TournamentMatchDto(
                        id = m.id,
                        round = m.round,
                        bracketSlot = m.bracketSlot,
                        whiteId = m.whiteId,
                        blackId = m.blackId,
                        status = m.status.name,
                        result = m.result?.name,
                        moveCount = m.moveCount,
                        summary = m.summary,
                        isTiebreak = m.isTiebreak,
                    )
                },
                activeMatchId = t.activeMatchId,
                championId = t.championId,
                isFinished = t.isFinished,
            ),
        )

        fun decodeTournament(raw: String): TournamentState {
            val dto = json.decodeFromString<TournamentStateDto>(raw)
            val activeId = dto.activeMatchId?.takeIf { it.isNotEmpty() }
            val players = dto.players.map { p ->
                TournamentPlayer(
                    id = p.id,
                    name = p.name,
                    isHuman = p.isHuman,
                    difficulty = p.difficulty?.takeIf { it.isNotEmpty() }?.let { Difficulty.fromId(it) },
                )
            }
            val matches = dto.matches.map { m ->
                val status = runCatching { MatchStatus.valueOf(m.status) }.getOrDefault(MatchStatus.PENDING)
                // Any bot match interrupted mid-PLAYING across process death cleanly resets to PENDING
                val safeStatus = if (status == MatchStatus.PLAYING && activeId != m.id) {
                    MatchStatus.PENDING
                } else {
                    status
                }
                val result = m.result?.takeIf { it.isNotEmpty() }?.let {
                    runCatching { MatchResult.valueOf(it) }.getOrNull()
                }
                TournamentMatch(
                    id = m.id,
                    round = m.round,
                    bracketSlot = m.bracketSlot,
                    whiteId = m.whiteId,
                    blackId = m.blackId,
                    status = safeStatus,
                    result = result,
                    moveCount = m.moveCount,
                    summary = m.summary?.takeIf { it.isNotEmpty() },
                    isTiebreak = m.isTiebreak,
                )
            }
            return TournamentState(
                id = dto.id,
                format = TournamentFormat.fromId(dto.format),
                clockPreset = ClockPreset.fromId(dto.clockPreset),
                twoPlayerMode = GameMode.fromId(dto.twoPlayerMode),
                players = players,
                matches = matches,
                activeMatchId = activeId,
                championId = dto.championId?.takeIf { it.isNotEmpty() },
                isFinished = dto.isFinished,
            )
        }
    }

    override fun loadSettings(): RetiSettings = RetiSettings(
        activeSet = ChessSetId.fromId(storage.getString(KEY_SET, ChessSetId.MODERN.id)),
        engineKind = EngineKind.fromId(storage.getString(KEY_ENGINE, EngineKind.KOTLIN.id)),
        soundEnabled = storage.getBoolean(KEY_SOUND, true),
        hapticsEnabled = storage.getBoolean(KEY_HAPTICS, true),
        showCoordinates = storage.getBoolean(KEY_COORDS, true),
        showLegalHints = storage.getBoolean(KEY_LEGAL_HINTS, true),
        moveCommentary = storage.getBoolean(KEY_COMMENTARY, true),
        coachingHints = storage.getBoolean(KEY_COACHING_HINTS, false),
        zenMode = storage.getBoolean(KEY_ZEN, false),
        matchAppIcon = storage.getBoolean(KEY_MATCH_ICON, true),
    )

    override fun saveSettings(settings: RetiSettings) {
        storage.edit {
            putString(KEY_SET, settings.activeSet.id)
            putString(KEY_ENGINE, settings.engineKind.id)
            putBoolean(KEY_SOUND, settings.soundEnabled)
            putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            putBoolean(KEY_COORDS, settings.showCoordinates)
            putBoolean(KEY_LEGAL_HINTS, settings.showLegalHints)
            putBoolean(KEY_COMMENTARY, settings.moveCommentary)
            putBoolean(KEY_COACHING_HINTS, settings.coachingHints)
            putBoolean(KEY_ZEN, settings.zenMode)
            putBoolean(KEY_MATCH_ICON, settings.matchAppIcon)
        }
    }

    override fun saveGame(snapshot: SavedGameSnapshot) {
        storage.putString(KEY_GAME_JSON, encodeSnapshot(snapshot))
    }

    override fun loadGame(): SavedGameSnapshot? {
        val raw = storage.getString(KEY_GAME_JSON) ?: return null
        return runCatching { decodeSnapshot(raw) }.getOrNull()
    }

    override fun saveTournament(state: TournamentState?) {
        if (state == null) {
            storage.remove(KEY_TOURNAMENT_JSON)
            return
        }
        storage.putString(KEY_TOURNAMENT_JSON, encodeTournament(state))
    }

    override fun loadTournament(): TournamentState? {
        val raw = storage.getString(KEY_TOURNAMENT_JSON) ?: return null
        return runCatching { decodeTournament(raw) }.getOrNull()
    }

    override fun loadSolvedPuzzles(): Set<String> = storage.getStringSet(KEY_SOLVED_PUZZLES)

    override fun saveSolvedPuzzles(ids: Set<String>) {
        storage.putStringSet(KEY_SOLVED_PUZZLES, ids)
    }
}

@Serializable
private data class SavedGameDto(
    val initialFen: String = BoardState.INITIAL_FEN,
    val uciMoves: List<String> = emptyList(),
    val mode: String = GameMode.VS_COMPUTER.id,
    val humanSide: String = Side.WHITE.name,
    val difficulty: String = Difficulty.CASUAL.id,
    val clockPreset: String = ClockPreset.UNTIMED.id,
    val whiteTimeMs: Long = 0L,
    val blackTimeMs: Long = 0L,
    val studyLabel: String? = null,
    val timedOutWinner: String? = null,
    val resignedWinner: String? = null,
    val tournamentMatchId: String? = null,
)

@Serializable
private data class TournamentPlayerDto(
    val id: String,
    val name: String,
    val isHuman: Boolean,
    val difficulty: String? = null,
)

@Serializable
private data class TournamentMatchDto(
    val id: String,
    val round: Int,
    val bracketSlot: Int = 0,
    val whiteId: String,
    val blackId: String,
    val status: String = MatchStatus.PENDING.name,
    val result: String? = null,
    val moveCount: Int = 0,
    val summary: String? = null,
    val isTiebreak: Boolean = false,
)

@Serializable
private data class TournamentStateDto(
    val id: String,
    val format: String,
    val clockPreset: String = ClockPreset.UNTIMED.id,
    val twoPlayerMode: String = GameMode.PASS_AND_PLAY.id,
    val players: List<TournamentPlayerDto> = emptyList(),
    val matches: List<TournamentMatchDto> = emptyList(),
    val activeMatchId: String? = null,
    val championId: String? = null,
    val isFinished: Boolean = false,
)
