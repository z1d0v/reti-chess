package com.reti.app.ui

import com.reti.app.audio.HapticsController
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.AscentEngine
import com.reti.app.chess.AscentRunState
import com.reti.app.chess.BoardState
import com.reti.app.chess.ChessMove
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.KotlinChessEngine
import com.reti.app.chess.Side
import com.reti.app.data.GameStore
import com.reti.app.theme.ChessSets
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random

/**
 * Coordinates **Ascent** Elo-ladder runs: launches progressively stronger bots, silently evaluates
 * human move quality off-thread for Accuracy % & Play Quality Elo, tracks all-time Personal Best
 * records/badges, and fires the themed 4.4-second Ascent finale ceremony when a run ends.
 */
internal class AscentCoordinator(
    private val scope: CoroutineScope,
    private val ui: MutableStateFlow<GameUiState>,
    private val store: GameStore,
    private val soundEngine: SoundPlayer,
    private val haptics: HapticsController,
    private val onStartAscentGame: (rungElo: Int, humanSide: Side, clockPreset: ClockPreset) -> Unit,
    private val onPersistCurrentGame: () -> Unit,
) {
    private val qualityEvalDispatcher = Dispatchers.Default.limitedParallelism(1)
    private val qualityEvalEngine = KotlinChessEngine()
    private val currentGameCpLosses = ArrayList<Int>()
    private var sampleGeneration = 0L
    private var lastEvalJob: Job? = null
    private var outcomeJob: Job? = null
    private var ceremonyNonce = 0L

    fun cancel() {
        lastEvalJob?.cancel()
        outcomeJob?.cancel()
    }

    fun clearCurrentGameSamples() {
        val gen = ++sampleGeneration
        val prevJob = lastEvalJob
        prevJob?.cancel()
        lastEvalJob = scope.launch(qualityEvalDispatcher) {
            prevJob?.join()
            if (gen == sampleGeneration) {
                currentGameCpLosses.clear()
            }
        }
    }

    /** Queues a fast (~20 ms) background centipawn-loss probe for one human move during an Ascent game. */
    fun recordHumanMoveForQuality(before: BoardState, playedMove: ChessMove) {
        if (!ui.value.isAscentGame) return
        val gen = sampleGeneration
        val prevJob = lastEvalJob
        lastEvalJob = scope.launch(qualityEvalDispatcher) {
            prevJob?.join()
            if (!isActive || gen != sampleGeneration) return@launch
            val cpLoss = qualityEvalEngine.evaluateMoveCentipawnLoss(before, playedMove)
            if (gen == sampleGeneration) {
                currentGameCpLosses.add(cpLoss)
            }
        }
    }

    fun startAscent(startElo: Int, clockPreset: ClockPreset) {
        cancel()
        clearCurrentGameSamples()
        val created = AscentEngine.createRun(
            id = nextRunId(),
            startElo = startElo,
            clockPreset = clockPreset,
        )
        store.saveAscentRun(created)
        ui.update {
            it.copy(
                ascentRun = created,
                ascentCeremony = null,
                gameEndAnimation = null,
            )
        }
        onStartAscentGame(created.currentRungElo, created.nextHumanSide, created.clockPreset)
    }

    fun replaySameSetup() {
        val prev = ui.value.ascentRun
        val startElo = prev?.startElo ?: AscentEngine.BASE_START_ELO
        val clock = prev?.clockPreset ?: ClockPreset.UNTIMED
        startAscent(startElo, clock)
    }

    fun launchNextRungOrOpenSheet() {
        val run = ui.value.ascentRun
        if (run == null || run.isFinished) {
            ui.update { it.copy(activeSheet = ActiveSheet.ASCENT) }
            return
        }
        clearCurrentGameSamples()
        onStartAscentGame(run.currentRungElo, run.nextHumanSide, run.clockPreset)
    }

    fun endRun() {
        cancel()
        clearCurrentGameSamples()
        store.saveAscentRun(null)
        ui.update {
            it.copy(
                ascentRun = null,
                activeAscentRungElo = null,
                ascentCeremony = null,
                gameEndAnimation = null,
            )
        }
        onPersistCurrentGame()
    }

    /**
     * Records a completed Ascent rung outcome. When the run ends (loss or conquering 2400),
     * updates the persistent Personal Best record & triggers the 4.4s themed Ascent Ceremony;
     * when the player wins or draws and climbs, invokes [onRunContinues] so the regular end-of-game
     * overlay plays normally.
     */
    fun recordActiveGameOutcome(
        outcome: GameOutcome,
        humanSide: Side,
        moveCount: Int,
        ceremonyDelayMs: Long,
        skipSignal: CompletableDeferred<Unit>? = null,
        onRunContinues: () -> Unit,
    ) {
        val cur = ui.value
        val activeRun = cur.ascentRun
        if (!cur.isAscentGame || activeRun == null || activeRun.isFinished) {
            onRunContinues()
            return
        }

        outcomeJob?.cancel()
        val pendingEval = lastEvalJob
        outcomeJob = scope.launch {
            // Give the final human move's ~20 ms quality eval a brief moment to complete
            if (pendingEval != null) {
                withTimeoutOrNull(250L) { pendingEval.join() }
            }
            val samples = withContext(qualityEvalDispatcher) { currentGameCpLosses.toList() }
            if (!isActive) return@launch

            val snap = ui.value
            val liveRun = snap.ascentRun ?: return@launch
            if (liveRun.isFinished) return@launch

            val (updatedRun, updatedRecord) = AscentEngine.recordRungOutcome(
                run = liveRun,
                outcome = outcome,
                humanSide = humanSide,
                moveCount = moveCount,
                humanCpLosses = samples,
                previousRecord = snap.ascentRecord,
            )

            store.saveAscentRun(updatedRun)
            if (updatedRecord != snap.ascentRecord) {
                store.saveAscentRecord(updatedRecord)
            }
            ui.update {
                it.copy(
                    ascentRun = updatedRun,
                    ascentRecord = updatedRecord,
                )
            }

            if (updatedRun.isFinished) {
                if (ui.value.settings.tableAnimations) {
                    if (ceremonyDelayMs > 0L) {
                        if (skipSignal != null) {
                            withTimeoutOrNull(ceremonyDelayMs) { skipSignal.await() }
                        } else {
                            delay(ceremonyDelayMs)
                        }
                    }
                    if (!isActive) return@launch
                    triggerCeremony(updatedRun)
                } else {
                    soundEngine.playGameOver(
                        isDraw = false,
                        enabled = ui.value.settings.soundEnabled,
                    )
                    haptics.onCheck(ui.value.settings.hapticsEnabled)
                }
            } else {
                onRunContinues()
            }
        }
    }

    fun replayCeremony() {
        val run = ui.value.ascentRun ?: return
        if (!run.isFinished) return
        ui.update { it.copy(activeSheet = ActiveSheet.NONE) }
        triggerCeremony(run)
    }

    fun dismissCeremony() {
        ui.update { it.copy(ascentCeremony = null) }
    }

    private fun triggerCeremony(finishedRun: AscentRunState) {
        val settings = ui.value.settings
        val ceremony = resolveAscentCeremony(
            run = finishedRun,
            setId = settings.activeSet,
            nonce = ++ceremonyNonce,
        ) ?: return

        val setSpec = ChessSets.of(settings.activeSet)
        val isFirst = ceremony.tier == AscentCeremonyTier.NEW_RECORD
        val isLast = ceremony.tier == AscentCeremonyTier.EARLY_FALL
        soundEngine.playCeremony(setSpec.soundProfile, isFirst = isFirst, isLast = isLast, enabled = settings.soundEnabled)
        if (isLast) {
            haptics.onCeremonyLastPlace(settings.hapticsEnabled)
        } else {
            haptics.onCeremonyTriumph(settings.hapticsEnabled)
        }
        ui.update { it.copy(ascentCeremony = ceremony, gameEndAnimation = null) }
    }

    private fun nextRunId(): String =
        "asc_${Random.Default.nextLong().toULong().toString(36)}"
}
