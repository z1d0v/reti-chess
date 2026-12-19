package com.reti.app.data

import com.reti.app.chess.AscentGameResult
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.AscentRunState
import com.reti.app.chess.AscentRungEntry
import com.reti.app.chess.BoardState
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameMode
import com.reti.app.chess.Side
import com.reti.app.theme.ChessSetId
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Local offline persistence boundary for settings, saved games, Ascent runs/records, and solved puzzles. */
interface GameStore {
    fun loadSettings(): RetiSettings
    fun saveSettings(settings: RetiSettings)
    fun saveGame(snapshot: SavedGameSnapshot)
    fun loadGame(): SavedGameSnapshot?
    fun saveAscentRun(state: AscentRunState?)
    fun loadAscentRun(): AscentRunState?
    fun saveAscentRecord(record: AscentRecord)
    fun loadAscentRecord(): AscentRecord
    fun loadSolvedPuzzles(): Set<String>
    fun saveSolvedPuzzles(ids: Set<String>)
}

/**
 * Shared pure-Kotlin [GameStore] implementation backed by [KeyValueStorage] and `kotlinx.serialization`.
 *
 * Uses explicit storage DTOs matching Reti's `reti_store_v1` JSON schema so existing installs
 * migrate seamlessly with zero data loss.
 */
class RetiGameStore(
    private val storage: KeyValueStorage,
) : GameStore {

    companion object {
        const val KEY_SET = "active_set"
        const val KEY_ENGINE = "engine_kind"
        const val KEY_SOUND = "sound_enabled"
        const val KEY_HAPTICS = "haptics_enabled"
        const val KEY_TABLE_ANIMATIONS = "table_animations"
        const val KEY_COORDS = "show_coordinates"
        const val KEY_LEGAL_HINTS = "show_legal_hints"
        const val KEY_COMMENTARY = "move_commentary"
        const val KEY_COACHING_HINTS = "coaching_hints"
        const val KEY_ZEN = "zen_mode"
        const val KEY_MATCH_ICON = "match_app_icon"
        const val KEY_GAME_JSON = "saved_game_json"
        const val KEY_ASCENT_RUN_JSON = "saved_ascent_run_json"
        const val KEY_ASCENT_RECORD_JSON = "saved_ascent_record_json"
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
                ascentRungElo = s.ascentRungElo,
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
                ascentRungElo = dto.ascentRungElo,
            )
        }

        fun encodeAscentRun(run: AscentRunState): String = json.encodeToString(
            AscentRunDto(
                id = run.id,
                startElo = run.startElo,
                currentRungElo = run.currentRungElo,
                nextHumanSide = run.nextHumanSide.name,
                clockPreset = run.clockPreset.id,
                entries = run.entries.map { e ->
                    AscentRungEntryDto(
                        rungNumber = e.rungNumber,
                        opponentElo = e.opponentElo,
                        humanSide = e.humanSide.name,
                        result = e.result.name,
                        moveCount = e.moveCount,
                        accuracyPercent = e.accuracyPercent,
                        avgCpLoss = e.avgCpLoss,
                        measuredMoves = e.measuredMoves,
                        summary = e.summary,
                    )
                },
                isFinished = run.isFinished,
                finalRunElo = run.finalRunElo,
                finalPlayQualityElo = run.finalPlayQualityElo,
                finalAccuracyPercent = run.finalAccuracyPercent,
                isNewRecord = run.isNewRecord,
            ),
        )

        fun decodeAscentRun(raw: String): AscentRunState {
            val dto = json.decodeFromString<AscentRunDto>(raw)
            return AscentRunState(
                id = dto.id,
                startElo = dto.startElo,
                currentRungElo = dto.currentRungElo,
                nextHumanSide = runCatching { Side.valueOf(dto.nextHumanSide) }.getOrDefault(Side.WHITE),
                clockPreset = ClockPreset.fromId(dto.clockPreset),
                entries = dto.entries.map { e ->
                    AscentRungEntry(
                        rungNumber = e.rungNumber,
                        opponentElo = e.opponentElo,
                        humanSide = runCatching { Side.valueOf(e.humanSide) }.getOrDefault(Side.WHITE),
                        result = runCatching { AscentGameResult.valueOf(e.result) }.getOrDefault(AscentGameResult.LOSS),
                        moveCount = e.moveCount,
                        accuracyPercent = e.accuracyPercent,
                        avgCpLoss = e.avgCpLoss,
                        measuredMoves = e.measuredMoves,
                        summary = e.summary,
                    )
                },
                isFinished = dto.isFinished,
                finalRunElo = dto.finalRunElo,
                finalPlayQualityElo = dto.finalPlayQualityElo,
                finalAccuracyPercent = dto.finalAccuracyPercent,
                isNewRecord = dto.isNewRecord,
            )
        }

        fun encodeAscentRecord(record: AscentRecord): String = json.encodeToString(
            AscentRecordDto(
                bestRunElo = record.bestRunElo,
                bestPlayElo = record.bestPlayElo,
                bestStreak = record.bestStreak,
                bestAccuracy = record.bestAccuracy,
                highestBotBeaten = record.highestBotBeaten,
                totalRuns = record.totalRuns,
            ),
        )

        fun decodeAscentRecord(raw: String): AscentRecord {
            val dto = json.decodeFromString<AscentRecordDto>(raw)
            return AscentRecord(
                bestRunElo = dto.bestRunElo,
                bestPlayElo = dto.bestPlayElo,
                bestStreak = dto.bestStreak,
                bestAccuracy = dto.bestAccuracy,
                highestBotBeaten = dto.highestBotBeaten,
                totalRuns = dto.totalRuns,
            )
        }
    }

    override fun loadSettings(): RetiSettings = RetiSettings(
        activeSet = ChessSetId.fromId(storage.getString(KEY_SET, ChessSetId.MODERN.id)),
        engineKind = EngineKind.fromId(storage.getString(KEY_ENGINE, EngineKind.KOTLIN.id)),
        soundEnabled = storage.getBoolean(KEY_SOUND, true),
        hapticsEnabled = storage.getBoolean(KEY_HAPTICS, true),
        tableAnimations = storage.getBoolean(KEY_TABLE_ANIMATIONS, true),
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
            putBoolean(KEY_TABLE_ANIMATIONS, settings.tableAnimations)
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

    override fun saveAscentRun(state: AscentRunState?) {
        if (state == null) {
            storage.remove(KEY_ASCENT_RUN_JSON)
            return
        }
        storage.putString(KEY_ASCENT_RUN_JSON, encodeAscentRun(state))
    }

    override fun loadAscentRun(): AscentRunState? {
        val raw = storage.getString(KEY_ASCENT_RUN_JSON) ?: return null
        return runCatching { decodeAscentRun(raw) }.getOrNull()
    }

    override fun saveAscentRecord(record: AscentRecord) {
        storage.putString(KEY_ASCENT_RECORD_JSON, encodeAscentRecord(record))
    }

    override fun loadAscentRecord(): AscentRecord {
        val raw = storage.getString(KEY_ASCENT_RECORD_JSON) ?: return AscentRecord()
        return runCatching { decodeAscentRecord(raw) }.getOrDefault(AscentRecord())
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
    val ascentRungElo: Int? = null,
)

@Serializable
private data class AscentRungEntryDto(
    val rungNumber: Int,
    val opponentElo: Int,
    val humanSide: String = Side.WHITE.name,
    val result: String = AscentGameResult.LOSS.name,
    val moveCount: Int = 0,
    val accuracyPercent: Int = 0,
    val avgCpLoss: Int = 0,
    val measuredMoves: Int = 0,
    val summary: String = "",
)

@Serializable
private data class AscentRunDto(
    val id: String,
    val startElo: Int = 600,
    val currentRungElo: Int = 600,
    val nextHumanSide: String = Side.WHITE.name,
    val clockPreset: String = ClockPreset.UNTIMED.id,
    val entries: List<AscentRungEntryDto> = emptyList(),
    val isFinished: Boolean = false,
    val finalRunElo: Int? = null,
    val finalPlayQualityElo: Int? = null,
    val finalAccuracyPercent: Int? = null,
    val isNewRecord: Boolean = false,
)

@Serializable
private data class AscentRecordDto(
    val bestRunElo: Int = 0,
    val bestPlayElo: Int = 0,
    val bestStreak: Int = 0,
    val bestAccuracy: Int = 0,
    val highestBotBeaten: Int = 0,
    val totalRuns: Int = 0,
)
