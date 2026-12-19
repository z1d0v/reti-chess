package com.reti.app.ui

import com.reti.app.audio.HapticsController
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.BoardState
import com.reti.app.chess.Difficulty
import com.reti.app.chess.EngineKind
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.KotlinChessEngine
import com.reti.app.chess.Maia3Engine
import com.reti.app.chess.MatchResult
import com.reti.app.chess.MatchStatus
import com.reti.app.chess.TournamentEngine
import com.reti.app.chess.TournamentFormat
import com.reti.app.chess.TournamentMatch
import com.reti.app.chess.TournamentState
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.GameMode
import com.reti.app.data.GameStore
import com.reti.app.data.SidePreference
import com.reti.app.theme.ChessSets
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Coordinates local tournament scheduling, human match handoffs, real background
 * bot-vs-bot chess games, and automatic 4.4-second themed finale ceremonies.
 */
internal class TournamentCoordinator(
    private val scope: CoroutineScope,
    private val ui: MutableStateFlow<GameUiState>,
    private val store: GameStore,
    private val soundEngine: SoundPlayer,
    private val haptics: HapticsController,
    private val fastBotMatchEngine: KotlinChessEngine,
    private val maia3Engine: Maia3Engine,
    private val onStartMatchGame: (GameMode, SidePreference, Difficulty, ClockPreset, String) -> Unit,
    private val onPersistCurrentGame: () -> Unit,
) {
    private var botMatchesJob: Job? = null
    private var ceremonyNonce = 0L

    fun resumeBackgroundMatchesIfNeeded() {
        val t = ui.value.tournament
        if (t != null && !t.isFinished) {
            scheduleBackgroundBotMatches()
        }
    }

    fun cancel() {
        botMatchesJob?.cancel()
    }

    fun startTournament(
        format: TournamentFormat,
        clockPreset: ClockPreset,
        twoPlayerMode: GameMode,
        humanNames: List<String>,
        botCounts: Map<Difficulty, Int>,
    ) {
        val roster = TournamentEngine.buildRoster(humanNames, botCounts)
        if (TournamentEngine.validateSetup(roster, format) != null) return
        botMatchesJob?.cancel()
        val created = TournamentEngine.createTournament(
            id = nextTournamentId(),
            format = format,
            clockPreset = clockPreset,
            twoPlayerMode = twoPlayerMode,
            players = roster,
        )
        store.saveTournament(created)
        ui.update { it.copy(tournament = created, activeTournamentMatchId = null, tournamentCeremony = null, gameEndAnimation = null) }
        scheduleBackgroundBotMatches()
    }

    fun replaySameRoster() {
        val prev = ui.value.tournament ?: return
        botMatchesJob?.cancel()
        val restarted = TournamentEngine.createTournament(
            id = nextTournamentId(),
            format = prev.format,
            clockPreset = prev.clockPreset,
            twoPlayerMode = prev.twoPlayerMode,
            players = prev.players,
        )
        store.saveTournament(restarted)
        ui.update { it.copy(tournament = restarted, activeTournamentMatchId = null, tournamentCeremony = null, gameEndAnimation = null) }
        scheduleBackgroundBotMatches()
    }

    private fun nextTournamentId(): String =
        "t_${Random.Default.nextLong().toULong().toString(36)}"

    fun endTournament() {
        botMatchesJob?.cancel()
        store.saveTournament(null)
        ui.update { it.copy(tournament = null, activeTournamentMatchId = null, tournamentCeremony = null, gameEndAnimation = null) }
        onPersistCurrentGame()
    }

    fun launchMatch(matchId: String) {
        val t = ui.value.tournament ?: return
        val match = t.matches.firstOrNull { it.id == matchId } ?: return
        if (match.status == MatchStatus.COMPLETED || t.isBotVsBot(match)) return

        // If already loaded and in progress on the board, dismiss sheet to resume cleanly
        if (ui.value.activeTournamentMatchId == matchId && !ui.value.outcome.isOver) {
            ui.update { it.copy(activeSheet = ActiveSheet.NONE) }
            return
        }

        val white = t.playerById(match.whiteId) ?: return
        val black = t.playerById(match.blackId) ?: return

        val marked = t.copy(
            activeMatchId = matchId,
            matches = t.matches.map { m ->
                when {
                    m.id == matchId -> m.copy(status = MatchStatus.PLAYING)
                    m.id == t.activeMatchId && m.status == MatchStatus.PLAYING -> m.copy(status = MatchStatus.PENDING)
                    else -> m
                }
            },
        )
        store.saveTournament(marked)
        ui.update { it.copy(tournament = marked) }

        val (gameMode, sidePref, diff) = when {
            white.isHuman && black.isHuman -> Triple(t.twoPlayerMode, SidePreference.WHITE, Difficulty.CASUAL)
            white.isHuman -> Triple(GameMode.VS_COMPUTER, SidePreference.WHITE, black.difficulty ?: Difficulty.CASUAL)
            else -> Triple(GameMode.VS_COMPUTER, SidePreference.BLACK, white.difficulty ?: Difficulty.CASUAL)
        }

        onStartMatchGame(gameMode, sidePref, diff, t.clockPreset, matchId)
        scheduleBackgroundBotMatches()
    }

    fun launchNextHumanMatchOrOpenSheet() {
        val t = ui.value.tournament
        if (t == null || t.isFinished) {
            ui.update { it.copy(activeSheet = ActiveSheet.TOURNAMENT) }
            return
        }
        val next = TournamentEngine.nextHumanMatch(t)
        if (next != null) {
            launchMatch(next.id)
        } else {
            ui.update { it.copy(activeSheet = ActiveSheet.TOURNAMENT) }
        }
    }

    fun recordActiveMatchOutcome(outcome: GameOutcome, moveCount: Int) {
        val cur = ui.value
        val matchId = cur.activeTournamentMatchId ?: return
        val t = cur.tournament ?: return
        val wasFinished = t.isFinished

        val res = when (outcome) {
            GameOutcome.WHITE_WINS_CHECKMATE,
            GameOutcome.WHITE_WINS_TIME,
            GameOutcome.WHITE_WINS_RESIGNATION -> MatchResult.WHITE_WIN
            GameOutcome.BLACK_WINS_CHECKMATE,
            GameOutcome.BLACK_WINS_TIME,
            GameOutcome.BLACK_WINS_RESIGNATION -> MatchResult.BLACK_WIN
            else -> MatchResult.DRAW
        }
        val summary = outcome.subtitle().removePrefix("By ").replaceFirstChar { it.uppercaseChar() }
        val updated = TournamentEngine.recordMatchResult(
            state = t,
            matchId = matchId,
            result = res,
            moveCount = moveCount,
            summary = summary,
        )
        store.saveTournament(updated)
        ui.update { it.copy(tournament = updated) }

        if (updated.isFinished && !wasFinished) {
            triggerCeremony(updated)
        } else if (!updated.isFinished) {
            scheduleBackgroundBotMatches()
        }
    }

    /** Replays the themed finale ceremony on demand (e.g., from the finished Tournament podium). */
    fun replayCeremony() {
        val t = ui.value.tournament ?: return
        if (!t.isFinished) return
        ui.update { it.copy(activeSheet = ActiveSheet.NONE) }
        triggerCeremony(t)
    }

    fun dismissCeremony() {
        ui.update { it.copy(tournamentCeremony = null) }
    }

    private fun triggerCeremony(finishedTournament: TournamentState) {
        val settings = ui.value.settings
        val ceremony = resolveTournamentCeremony(
            tournament = finishedTournament,
            setId = settings.activeSet,
            nonce = ++ceremonyNonce,
        ) ?: return

        val setSpec = ChessSets.of(settings.activeSet)
        val isFirst = ceremony.tier == CeremonyTier.FIRST
        val isLast = ceremony.tier == CeremonyTier.LAST
        soundEngine.playCeremony(setSpec.soundProfile, isFirst = isFirst, isLast = isLast, enabled = settings.soundEnabled)
        if (isLast) {
            haptics.onCeremonyLastPlace(settings.hapticsEnabled)
        } else {
            haptics.onCeremonyTriumph(settings.hapticsEnabled)
        }

        ui.update { it.copy(tournamentCeremony = ceremony, gameEndAnimation = null) }
    }

    private fun scheduleBackgroundBotMatches() {
        if (botMatchesJob?.isActive == true) return
        botMatchesJob = scope.launch {
            while (isActive) {
                val t = ui.value.tournament ?: break
                if (t.isFinished) break
                val nextBot = TournamentEngine.pendingBotMatches(t)
                    .minWithOrNull(compareBy<TournamentMatch> { it.round }.thenBy { it.bracketSlot })
                    ?: break

                val white = t.playerById(nextBot.whiteId) ?: break
                val black = t.playerById(nextBot.blackId) ?: break
                val wDiff = white.difficulty ?: Difficulty.CASUAL
                val bDiff = black.difficulty ?: Difficulty.CASUAL

                ui.update { st ->
                    val curT = st.tournament ?: return@update st
                    val playingT = curT.copy(
                        matches = curT.matches.map { m ->
                            if (m.id == nextBot.id && m.status == MatchStatus.PENDING) {
                                m.copy(status = MatchStatus.PLAYING)
                            } else {
                                m
                            }
                        },
                    )
                    st.copy(tournament = playingT)
                }

                val useMaia = ui.value.settings.engineKind == EngineKind.MAIA3
                val engine = if (useMaia) maia3Engine else fastBotMatchEngine

                val outcome = withContext(Dispatchers.Default) {
                    TournamentEngine.playRealBotMatch(
                        whiteDifficulty = wDiff,
                        blackDifficulty = bDiff,
                        engine = engine,
                        evaluator = fastBotMatchEngine,
                    )
                }
                if (!isActive) break

                var justFinished: TournamentState? = null
                ui.update { st ->
                    val curT = st.tournament ?: return@update st
                    if (curT.id != t.id) return@update st
                    val wasFinished = curT.isFinished
                    val updated = TournamentEngine.recordMatchResult(
                        state = curT,
                        matchId = nextBot.id,
                        result = outcome.result,
                        moveCount = outcome.moveCount,
                        summary = outcome.summary,
                    )
                    store.saveTournament(updated)
                    if (updated.isFinished && !wasFinished) {
                        justFinished = updated
                    }
                    st.copy(tournament = updated)
                }
                justFinished?.let { triggerCeremony(it) }
            }
        }
    }
}
