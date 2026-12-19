package com.reti.app.data

import android.content.Context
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
import org.json.JSONArray
import org.json.JSONObject

/** Lightweight local SharedPreferences + JSON persistence (zero cloud, instant auto-save). */
class GameStore(context: Context) {

    private val prefs = context.getSharedPreferences("reti_store_v1", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SET = "active_set"
        private const val KEY_ENGINE = "engine_kind"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_COORDS = "show_coordinates"
        private const val KEY_LEGAL_HINTS = "show_legal_hints"
        private const val KEY_COMMENTARY = "move_commentary"
        private const val KEY_COACHING_HINTS = "coaching_hints"
        private const val KEY_ZEN = "zen_mode"
        private const val KEY_MATCH_ICON = "match_app_icon"
        private const val KEY_GAME_JSON = "saved_game_json"
        private const val KEY_TOURNAMENT_JSON = "saved_tournament_json"
        private const val KEY_SOLVED_PUZZLES = "solved_puzzle_ids"
    }

    fun loadSettings(): RetiSettings = RetiSettings(
        activeSet = ChessSetId.fromId(prefs.getString(KEY_SET, ChessSetId.MODERN.id)),
        engineKind = EngineKind.fromId(prefs.getString(KEY_ENGINE, EngineKind.KOTLIN.id)),
        soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
        showCoordinates = prefs.getBoolean(KEY_COORDS, true),
        showLegalHints = prefs.getBoolean(KEY_LEGAL_HINTS, true),
        moveCommentary = prefs.getBoolean(KEY_COMMENTARY, true),
        coachingHints = prefs.getBoolean(KEY_COACHING_HINTS, false),
        zenMode = prefs.getBoolean(KEY_ZEN, false),
        matchAppIcon = prefs.getBoolean(KEY_MATCH_ICON, true),
    )

    fun saveSettings(settings: RetiSettings) {
        prefs.edit()
            .putString(KEY_SET, settings.activeSet.id)
            .putString(KEY_ENGINE, settings.engineKind.id)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_COORDS, settings.showCoordinates)
            .putBoolean(KEY_LEGAL_HINTS, settings.showLegalHints)
            .putBoolean(KEY_COMMENTARY, settings.moveCommentary)
            .putBoolean(KEY_COACHING_HINTS, settings.coachingHints)
            .putBoolean(KEY_ZEN, settings.zenMode)
            .putBoolean(KEY_MATCH_ICON, settings.matchAppIcon)
            .apply()
    }

    fun saveGame(snapshot: SavedGameSnapshot) {
        val json = encodeSnapshot(snapshot)
        prefs.edit().putString(KEY_GAME_JSON, json).apply()
    }

    fun loadGame(): SavedGameSnapshot? {
        val raw = prefs.getString(KEY_GAME_JSON, null) ?: return null
        return runCatching { decodeSnapshot(raw) }.getOrNull()
    }

    fun encodeSnapshot(s: SavedGameSnapshot): String {
        val moves = JSONArray()
        for (m in s.uciMoves) moves.put(m)
        return JSONObject().apply {
            put("initialFen", s.initialFen)
            put("uciMoves", moves)
            put("mode", s.mode.id)
            put("humanSide", s.humanSide.name)
            put("difficulty", s.difficulty.id)
            put("clockPreset", s.clockPreset.id)
            put("whiteTimeMs", s.whiteTimeMs)
            put("blackTimeMs", s.blackTimeMs)
            if (s.studyLabel != null) put("studyLabel", s.studyLabel)
            if (s.timedOutWinner != null) put("timedOutWinner", s.timedOutWinner.name)
            if (s.resignedWinner != null) put("resignedWinner", s.resignedWinner.name)
            if (s.tournamentMatchId != null) put("tournamentMatchId", s.tournamentMatchId)
        }.toString()
    }

    fun decodeSnapshot(raw: String): SavedGameSnapshot {
        val obj = JSONObject(raw)
        val arr = obj.optJSONArray("uciMoves") ?: JSONArray()
        val ucis = ArrayList<String>(arr.length())
        for (i in 0 until arr.length()) {
            ucis.add(arr.getString(i))
        }
        val human = runCatching { Side.valueOf(obj.optString("humanSide", "WHITE")) }.getOrDefault(Side.WHITE)
        val timedWinner = obj.optString("timedOutWinner", "").takeIf { it.isNotEmpty() }?.let {
            runCatching { Side.valueOf(it) }.getOrNull()
        }
        val resignedWinner = obj.optString("resignedWinner", "").takeIf { it.isNotEmpty() }?.let {
            runCatching { Side.valueOf(it) }.getOrNull()
        }
        return SavedGameSnapshot(
            initialFen = obj.optString("initialFen", BoardState.INITIAL_FEN),
            uciMoves = ucis,
            mode = GameMode.fromId(obj.optString("mode", GameMode.VS_COMPUTER.id)),
            humanSide = human,
            difficulty = Difficulty.fromId(obj.optString("difficulty", Difficulty.CASUAL.id)),
            clockPreset = ClockPreset.fromId(obj.optString("clockPreset", ClockPreset.UNTIMED.id)),
            whiteTimeMs = obj.optLong("whiteTimeMs", 0L),
            blackTimeMs = obj.optLong("blackTimeMs", 0L),
            studyLabel = obj.optString("studyLabel", "").takeIf { it.isNotEmpty() },
            timedOutWinner = timedWinner,
            resignedWinner = resignedWinner,
            tournamentMatchId = obj.optString("tournamentMatchId", "").takeIf { it.isNotEmpty() },
        )
    }

    fun saveTournament(state: TournamentState?) {
        if (state == null) {
            prefs.edit().remove(KEY_TOURNAMENT_JSON).apply()
            return
        }
        prefs.edit().putString(KEY_TOURNAMENT_JSON, encodeTournament(state)).apply()
    }

    fun loadSolvedPuzzles(): Set<String> =
        prefs.getStringSet(KEY_SOLVED_PUZZLES, emptySet())?.toSet() ?: emptySet()

    fun saveSolvedPuzzles(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_SOLVED_PUZZLES, ids.toSet()).apply()
    }

    fun loadTournament(): TournamentState? {
        val raw = prefs.getString(KEY_TOURNAMENT_JSON, null) ?: return null
        return runCatching { decodeTournament(raw) }.getOrNull()
    }

    fun encodeTournament(t: TournamentState): String {
        val playersArr = JSONArray()
        for (p in t.players) {
            playersArr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("isHuman", p.isHuman)
                    if (p.difficulty != null) put("difficulty", p.difficulty.id)
                },
            )
        }
        val matchesArr = JSONArray()
        for (m in t.matches) {
            matchesArr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("round", m.round)
                    put("bracketSlot", m.bracketSlot)
                    put("whiteId", m.whiteId)
                    put("blackId", m.blackId)
                    put("status", m.status.name)
                    if (m.result != null) put("result", m.result.name)
                    put("moveCount", m.moveCount)
                    if (m.summary != null) put("summary", m.summary)
                    put("isTiebreak", m.isTiebreak)
                },
            )
        }
        return JSONObject().apply {
            put("id", t.id)
            put("format", t.format.id)
            put("clockPreset", t.clockPreset.id)
            put("twoPlayerMode", t.twoPlayerMode.id)
            put("players", playersArr)
            put("matches", matchesArr)
            if (t.activeMatchId != null) put("activeMatchId", t.activeMatchId)
            if (t.championId != null) put("championId", t.championId)
            put("isFinished", t.isFinished)
        }.toString()
    }

    fun decodeTournament(raw: String): TournamentState {
        val obj = JSONObject(raw)
        val pArr = obj.getJSONArray("players")
        val players = ArrayList<TournamentPlayer>(pArr.length())
        for (i in 0 until pArr.length()) {
            val po = pArr.getJSONObject(i)
            val diff = po.optString("difficulty", "").takeIf { it.isNotEmpty() }?.let { Difficulty.fromId(it) }
            players.add(
                TournamentPlayer(
                    id = po.getString("id"),
                    name = po.getString("name"),
                    isHuman = po.getBoolean("isHuman"),
                    difficulty = diff,
                ),
            )
        }
        val mArr = obj.getJSONArray("matches")
        val matches = ArrayList<TournamentMatch>(mArr.length())
        for (i in 0 until mArr.length()) {
            val mo = mArr.getJSONObject(i)
            val status = runCatching { MatchStatus.valueOf(mo.getString("status")) }.getOrDefault(MatchStatus.PENDING)
            // Any bot match interrupted mid-PLAYING across process death cleanly resets to PENDING
            val safeStatus = if (status == MatchStatus.PLAYING && obj.optString("activeMatchId", "") != mo.getString("id")) {
                MatchStatus.PENDING
            } else {
                status
            }
            val res = mo.optString("result", "").takeIf { it.isNotEmpty() }?.let {
                runCatching { MatchResult.valueOf(it) }.getOrNull()
            }
            matches.add(
                TournamentMatch(
                    id = mo.getString("id"),
                    round = mo.getInt("round"),
                    bracketSlot = mo.optInt("bracketSlot", 0),
                    whiteId = mo.getString("whiteId"),
                    blackId = mo.getString("blackId"),
                    status = safeStatus,
                    result = res,
                    moveCount = mo.optInt("moveCount", 0),
                    summary = mo.optString("summary", "").takeIf { it.isNotEmpty() },
                    isTiebreak = mo.optBoolean("isTiebreak", false),
                ),
            )
        }
        return TournamentState(
            id = obj.getString("id"),
            format = TournamentFormat.fromId(obj.getString("format")),
            clockPreset = ClockPreset.fromId(obj.optString("clockPreset", ClockPreset.UNTIMED.id)),
            twoPlayerMode = GameMode.fromId(obj.optString("twoPlayerMode", GameMode.PASS_AND_PLAY.id)),
            players = players,
            matches = matches,
            activeMatchId = obj.optString("activeMatchId", "").takeIf { it.isNotEmpty() },
            championId = obj.optString("championId", "").takeIf { it.isNotEmpty() },
            isFinished = obj.optBoolean("isFinished", false),
        )
    }
}
