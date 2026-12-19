package com.reti.app.data

import com.reti.app.audio.HapticsController
import com.reti.app.audio.RetiSoundSynth
import com.reti.app.audio.SoundPlayer
import com.reti.app.chess.AscentEngine
import com.reti.app.chess.AscentRank
import com.reti.app.chess.AscentRecord
import com.reti.app.chess.BoardState
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.GameMode
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.GameRules
import com.reti.app.chess.MaiaModelRunner
import com.reti.app.chess.MaiaRawOutput
import com.reti.app.chess.MoveGen
import com.reti.app.chess.PieceType
import com.reti.app.chess.PuzzleCatalog
import com.reti.app.chess.Side
import com.reti.app.chess.Squares
import com.reti.app.theme.AppIconAliases
import com.reti.app.theme.CaptureAnimationStyle
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.ChessSets
import com.reti.app.theme.SoundProfile
import com.reti.app.ui.AscentCeremonyTier
import com.reti.app.ui.GameEndKind
import com.reti.app.ui.GameUiState
import com.reti.app.ui.RetiGameController
import com.reti.app.ui.components.formatClock
import com.reti.app.ui.resolveAscentCeremony
import com.reti.app.ui.resolveGameEndAnimation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.TimeSource

class RetiPolicyTest {

    @Test
    fun undoStrictlyDisabledInPlayerToPlayerAscentAndPuzzleModes() {
        assertTrue(GameMode.VS_COMPUTER.allowsUndo)
        assertFalse(GameMode.PASS_AND_PLAY.allowsUndo)
        assertFalse(GameMode.TABLETOP.allowsUndo)

        val casualState = GameUiState(mode = GameMode.VS_COMPUTER)
        assertTrue(casualState.allowsUndo)

        val ascentRun = AscentEngine.createRun(id = "a_policy", startElo = 600)
        val ascentState = GameUiState(
            mode = GameMode.VS_COMPUTER,
            ascentRun = ascentRun,
            activeAscentRungElo = 600,
        )
        assertTrue(ascentState.isAscentGame)
        assertFalse(ascentState.allowsUndo)
        assertFalse(ascentState.canUndo)

        val puzzleState = GameUiState(
            mode = GameMode.VS_COMPUTER,
            activePuzzle = PuzzleCatalog.ALL.first(),
        )
        assertTrue(puzzleState.isPuzzleMode)
        assertFalse(puzzleState.allowsUndo)
        assertFalse(puzzleState.canUndo)
    }

    @Test
    fun coachingHintsOffByDefaultAndRestrictedToCasualVsComputer() {
        assertFalse(RetiSettings().coachingHints)
        assertFalse(GameUiState(mode = GameMode.VS_COMPUTER).allowsCoachingHint)

        val enabled = RetiSettings(coachingHints = true)
        assertTrue(GameUiState(settings = enabled, mode = GameMode.VS_COMPUTER).allowsCoachingHint)
        assertFalse(GameUiState(settings = enabled, mode = GameMode.PASS_AND_PLAY).allowsCoachingHint)
        assertFalse(GameUiState(settings = enabled, mode = GameMode.TABLETOP).allowsCoachingHint)
        assertFalse(
            GameUiState(
                settings = enabled,
                mode = GameMode.VS_COMPUTER,
                activePuzzle = PuzzleCatalog.ALL.first(),
            ).allowsCoachingHint,
        )

        val ascentRun = AscentEngine.createRun(id = "a_hint", startElo = 800)
        assertFalse(
            GameUiState(
                settings = enabled,
                mode = GameMode.VS_COMPUTER,
                ascentRun = ascentRun,
                activeAscentRungElo = 800,
            ).allowsCoachingHint,
        )
    }

    @Test
    fun commentSwipeRecallRequiresBothCurrentAndPreviousComments() {
        val none = GameUiState()
        assertFalse(none.canSwipeToPreviousComment)

        val single = GameUiState(moveComment = "Classical opening to claim the center.")
        assertFalse(single.canSwipeToPreviousComment)

        val both = GameUiState(
            moveComment = "Black strikes back along the diagonal.",
            previousMoveComment = "White develops the knight toward the center.",
        )
        assertTrue(both.canSwipeToPreviousComment)
    }

    @Test
    fun allFiveSetsExistWithRoninFirstAndDistinctLauncherIcons() {
        assertEquals(
            listOf(ChessSetId.RONIN, ChessSetId.WASHI, ChessSetId.FABLE, ChessSetId.MODERN, ChessSetId.WALNUT),
            ChessSets.ALL.map { it.id },
        )
        assertFalse(ChessSets.RONIN.isDark, "Ronin should be a light sunlit emerald courtyard table")
        assertEquals(ChessSetId.RONIN, ChessSetId.fromId("citadel"), "Legacy saved citadel IDs migrate cleanly to Ronin")
        assertEquals(ChessSetId.MODERN, ChessSetId.fromId("sage-bureau"), "Removed legacy IDs fall back gracefully to Modern")
        assertEquals(ChessSetId.MODERN, ChessSetId.fromId("atlas-liner"), "Removed legacy IDs fall back gracefully to Modern")

        val fightSets = ChessSets.ALL.filter { it.id.hasFightAnimation }.map { it.id }
        assertEquals(listOf(ChessSetId.RONIN, ChessSetId.FABLE), fightSets)
        assertEquals(CaptureAnimationStyle.MODERN_ARCHITECTURAL, ChessSetId.MODERN.captureStyle)
        assertEquals(CaptureAnimationStyle.WASHI_ZEN, ChessSetId.WASHI.captureStyle)
        assertEquals(CaptureAnimationStyle.WALNUT_HEIRLOOM, ChessSetId.WALNUT.captureStyle)
        assertTrue(ChessSets.ALL.all { it.id.hasCustomCaptureAnimation }, "Every table should have bespoke capture choreography")
        assertTrue(ChessSets.WASHI.slideDurationMs >= 400, "Washi should use an unhurried slow-motion glide")
        assertTrue(RetiSettings().tableAnimations, "Table animations should be on by default and toggleable in Settings")

        val aliases = ChessSetId.entries.map { AppIconAliases.aliasName(it, matchTableIcon = true) }.toSet()
        assertEquals(5, aliases.size)
        assertEquals(ChessSetId.RONIN, RetiSettings().activeSet, "Ronin should be the default table on fresh installs")
        assertEquals(ChessSetId.RONIN, AppIconAliases.defaultSet)
        assertEquals(
            AppIconAliases.aliasName(ChessSetId.RONIN, matchTableIcon = true),
            AppIconAliases.aliasName(ChessSetId.MODERN, matchTableIcon = false),
        )
    }

    @Test
    fun ascentCeremonyResolvesNewRecordMilestoneAndEarlyFallAccurately() {
        val activeRun = AscentEngine.createRun(id = "a_ceremony", startElo = 600)
        assertNull(resolveAscentCeremony(activeRun, ChessSetId.RONIN, 1L), "Unfinished Ascent run must not trigger ceremony")

        // 1. New Record run (beat 600, lose at 800 against empty prior record)
        var run = activeRun
        var record = AscentRecord()
        run = AscentEngine.recordRungOutcome(run, GameOutcome.WHITE_WINS_CHECKMATE, Side.WHITE, 20, List(10) { 10 }, record).first
        val (newRecordRun, updatedRecord) = AscentEngine.recordRungOutcome(
            run, GameOutcome.WHITE_WINS_CHECKMATE, Side.BLACK, 28, List(14) { 40 }, record,
        )
        record = updatedRecord
        assertTrue(newRecordRun.isFinished)
        val recordCeremony = resolveAscentCeremony(newRecordRun, ChessSetId.RONIN, 1L)
        assertNotNull(recordCeremony)
        assertEquals(AscentCeremonyTier.NEW_RECORD, recordCeremony.tier)
        assertTrue(recordCeremony.isNewRecord)

        // 2. Milestone run (win 1 rung, lose rung 2, below a high existing record)
        val highRecord = AscentRecord(bestRunElo = 1850, bestPlayElo = 1800, bestStreak = 8, totalRuns = 4)
        var midRun = AscentEngine.createRun(id = "a_mid", startElo = 600)
        midRun = AscentEngine.recordRungOutcome(midRun, GameOutcome.WHITE_WINS_CHECKMATE, Side.WHITE, 30, List(15) { 45 }, highRecord).first
        val (finishedMid, _) = AscentEngine.recordRungOutcome(
            midRun, GameOutcome.WHITE_WINS_CHECKMATE, Side.BLACK, 32, List(16) { 60 }, highRecord,
        )
        val midCeremony = resolveAscentCeremony(finishedMid, ChessSetId.WALNUT, 2L)
        assertNotNull(midCeremony)
        assertEquals(AscentCeremonyTier.MILESTONE, midCeremony.tier)
        assertFalse(midCeremony.isNewRecord)

        // 3. Early Fall (loss on Rung 1)
        val fallStart = AscentEngine.createRun(id = "a_fall", startElo = 600)
        val (finishedFall, _) = AscentEngine.recordRungOutcome(
            fallStart, GameOutcome.BLACK_WINS_CHECKMATE, Side.WHITE, 14, List(7) { 150 }, highRecord,
        )
        val fallCeremony = resolveAscentCeremony(finishedFall, ChessSetId.FABLE, 3L)
        assertNotNull(fallCeremony)
        assertEquals(AscentCeremonyTier.EARLY_FALL, fallCeremony.tier)
        assertEquals(AscentRank.NOVICE, fallCeremony.rank)
    }

    @Test
    fun gameEndAnimationResolvesVictoryDefeatAndDrawCorrectly() {
        assertNull(
            resolveGameEndAnimation(GameOutcome.IN_PROGRESS, GameMode.VS_COMPUTER, Side.WHITE, ChessSetId.MODERN, 1L),
        )

        val winVsAi = resolveGameEndAnimation(
            GameOutcome.WHITE_WINS_CHECKMATE,
            GameMode.VS_COMPUTER,
            Side.WHITE,
            ChessSetId.RONIN,
            2L,
        )
        assertNotNull(winVsAi)
        assertEquals(GameEndKind.VICTORY, winVsAi.kind)
        assertEquals(Side.WHITE, winVsAi.winnerSide)
        assertEquals(ChessSetId.RONIN, winVsAi.setId)
        assertTrue(winVsAi.isCheckmate)

        val lossVsAi = resolveGameEndAnimation(
            GameOutcome.BLACK_WINS_TIME,
            GameMode.VS_COMPUTER,
            Side.WHITE,
            ChessSetId.WALNUT,
            3L,
        )
        assertNotNull(lossVsAi)
        assertEquals(GameEndKind.DEFEAT, lossVsAi.kind)
        assertEquals(Side.BLACK, lossVsAi.winnerSide)
        assertFalse(lossVsAi.isCheckmate)

        val localWin = resolveGameEndAnimation(
            GameOutcome.BLACK_WINS_CHECKMATE,
            GameMode.PASS_AND_PLAY,
            Side.WHITE,
            ChessSetId.WASHI,
            4L,
        )
        assertNotNull(localWin)
        assertEquals(GameEndKind.VICTORY, localWin.kind)
        assertEquals(Side.BLACK, localWin.winnerSide)
        assertTrue(localWin.isCheckmate)

        val draw = resolveGameEndAnimation(
            GameOutcome.DRAW_STALEMATE,
            GameMode.TABLETOP,
            Side.WHITE,
            ChessSetId.FABLE,
            5L,
        )
        assertNotNull(draw)
        assertEquals(GameEndKind.DRAW, draw.kind)
        assertNull(draw.winnerSide)
        assertFalse(draw.isCheckmate)
    }

    @Test
    fun resignationPolicyOutcomeAndAnimationWorkAcrossModes() {
        val liveVsAi = GameUiState(mode = GameMode.VS_COMPUTER, humanSide = Side.BLACK)
        assertTrue(liveVsAi.canResign)
        assertEquals(Side.BLACK, liveVsAi.resigningSide)

        val liveTwoPlayer = GameUiState(mode = GameMode.PASS_AND_PLAY, board = BoardState.INITIAL)
        assertTrue(liveTwoPlayer.canResign)
        assertEquals(Side.WHITE, liveTwoPlayer.resigningSide)

        val puzzleState = GameUiState(mode = GameMode.VS_COMPUTER, activePuzzle = PuzzleCatalog.ALL.first())
        assertFalse(puzzleState.canResign)

        val finishedState = GameUiState(mode = GameMode.VS_COMPUTER, outcome = GameOutcome.BLACK_WINS_RESIGNATION)
        assertFalse(finishedState.canResign)

        assertEquals("White wins", GameOutcome.WHITE_WINS_RESIGNATION.title())
        assertEquals("By resignation", GameOutcome.WHITE_WINS_RESIGNATION.subtitle())
        assertEquals("1-0", GameOutcome.WHITE_WINS_RESIGNATION.pgnResult)
        assertEquals("Black wins", GameOutcome.BLACK_WINS_RESIGNATION.title())
        assertEquals("By resignation", GameOutcome.BLACK_WINS_RESIGNATION.subtitle())
        assertEquals("0-1", GameOutcome.BLACK_WINS_RESIGNATION.pgnResult)

        val resignVsAi = resolveGameEndAnimation(
            GameOutcome.BLACK_WINS_RESIGNATION,
            GameMode.VS_COMPUTER,
            Side.WHITE,
            ChessSetId.WALNUT,
            6L,
        )
        assertNotNull(resignVsAi)
        assertEquals(GameEndKind.DEFEAT, resignVsAi.kind)
        assertEquals(Side.BLACK, resignVsAi.winnerSide)
        assertEquals("By resignation", resignVsAi.subtitle)
        assertFalse(resignVsAi.isCheckmate)

        val resignLocal = resolveGameEndAnimation(
            GameOutcome.WHITE_WINS_RESIGNATION,
            GameMode.TABLETOP,
            Side.WHITE,
            ChessSetId.MODERN,
            7L,
        )
        assertNotNull(resignLocal)
        assertEquals(GameEndKind.VICTORY, resignLocal.kind)
        assertEquals(Side.WHITE, resignLocal.winnerSide)
        assertFalse(resignLocal.isCheckmate)
    }

    @Test
    fun pgnExportAndReti1921StudyMoveLegality() {
        val study = BoardState.RETI_1921_STUDY
        val kg7 = MoveGen.parseUci(study, "h8g7")
        assertNotNull(kg7, "1. Kg7! must be legal in the 1921 Réti Study")
        assertEquals("Kg7", MoveGen.toSan(study, kg7))

        val pgn = GameRules.exportPgn(
            initialFen = BoardState.INITIAL_FEN,
            sanMoves = listOf("Nf3", "d5", "c4"),
            outcome = GameOutcome.IN_PROGRESS,
            whiteName = "You",
            blackName = "Maia-3 (1400)",
            openingName = "Réti Opening · Classical",
        )
        assertTrue(pgn.contains("[Opening \"Réti Opening · Classical\"]"))
        assertTrue(pgn.contains("1. Nf3 d5 2. c4 *"))
    }

    @Test
    fun retiGameStorePreservesLegacyJsonSchemaAndRoundTripsAscentCleanly() {
        val legacySnapshotJson = """
            {
              "initialFen": "${BoardState.INITIAL_FEN}",
              "uciMoves": ["e2e4", "e7e5"],
              "mode": "pass_and_play",
              "humanSide": "BLACK",
              "difficulty": "club",
              "clockPreset": "5+0",
              "whiteTimeMs": 295000,
              "blackTimeMs": 298000,
              "resignedWinner": "WHITE",
              "tournamentMatchId": "legacy_ignored_field"
            }
        """.trimIndent()

        val decoded = RetiGameStore.decodeSnapshot(legacySnapshotJson)
        assertEquals(listOf("e2e4", "e7e5"), decoded.uciMoves)
        assertEquals(GameMode.PASS_AND_PLAY, decoded.mode)
        assertEquals(Side.BLACK, decoded.humanSide)
        assertEquals(Difficulty.CLUB, decoded.difficulty)
        assertEquals(ClockPreset.BLITZ_5_0, decoded.clockPreset)
        assertEquals(Side.WHITE, decoded.resignedWinner)
        assertNull(decoded.timedOutWinner)
        assertNull(decoded.ascentRungElo)

        val ascentSnapshot = decoded.copy(mode = GameMode.VS_COMPUTER, ascentRungElo = 1350)
        val roundTripped = RetiGameStore.decodeSnapshot(RetiGameStore.encodeSnapshot(ascentSnapshot))
        assertEquals(ascentSnapshot, roundTripped)

        var run = AscentEngine.createRun(id = "a_json", startElo = 800, clockPreset = ClockPreset.BLITZ_3_2)
        val initialRec = AscentRecord(bestRunElo = 1150, bestPlayElo = 1210, bestStreak = 3, bestAccuracy = 84, highestBotBeaten = 1100, totalRuns = 2)
        run = AscentEngine.recordRungOutcome(run, GameOutcome.WHITE_WINS_CHECKMATE, Side.WHITE, 21, List(10) { 12 }, initialRec).first
        val (finishedRun, updatedRecord) = AscentEngine.recordRungOutcome(
            run, GameOutcome.WHITE_WINS_CHECKMATE, Side.BLACK, 35, List(17) { 55 }, initialRec,
        )
        assertEquals(finishedRun, RetiGameStore.decodeAscentRun(RetiGameStore.encodeAscentRun(finishedRun)))
        assertEquals(updatedRecord, RetiGameStore.decodeAscentRecord(RetiGameStore.encodeAscentRecord(updatedRecord)))
    }

    @Test
    fun pureKotlinSoundSynthAndClockFormattingWorkWithoutJvmDeps() {
        val pcm = RetiSoundSynth.synthTap(540.0, 1180.0, 0.05, noise = 0.14)
        val wav = RetiSoundSynth.encodeWavBytes(pcm)
        assertEquals(44 + pcm.size * 2, wav.size)
        assertEquals("RIFF", wav.copyOfRange(0, 4).decodeToString())
        assertEquals("WAVE", wav.copyOfRange(8, 12).decodeToString())
        assertEquals("data", wav.copyOfRange(36, 40).decodeToString())

        val washiCap = RetiSoundSynth.synthWashiZenCapture()
        assertTrue(washiCap.size > RetiSoundSynth.SAMPLE_RATE, "Washi Zen capture chime should last > 1s")
        assertTrue(RetiSoundSynth.synthModernCapture().size > RetiSoundSynth.SAMPLE_RATE / 3)
        assertTrue(RetiSoundSynth.synthWalnutCapture().size > RetiSoundSynth.SAMPLE_RATE / 2)

        assertEquals("0:00.0", formatClock(0L))
        assertEquals("0:09.4", formatClock(9_450L))
        assertEquals("0:19.9", formatClock(19_999L))
        assertEquals("0:20", formatClock(20_000L))
        assertEquals("5:00", formatClock(300_000L))
    }

    @Test
    fun skipActiveCaptureAnimationWakesEngineReplyImmediatelyDuringRoninDuel() = runTest {
        withContext(Dispatchers.Default) {
            val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val controller = createTestController(controllerScope)
            try {
                // Simple capture position on default Ronin table (1,960 ms duel pacing wait)
                controller.startNewGame(
                    mode = GameMode.VS_COMPUTER,
                    sidePreference = SidePreference.WHITE,
                    difficulty = Difficulty.SPROUT,
                    clockPreset = ClockPreset.UNTIMED,
                    initialFen = "4k3/8/8/3p4/4P3/8/8/4K3 w - - 0 1",
                    persist = false,
                )
                assertEquals(ChessSetId.RONIN, controller.ui.value.settings.activeSet)

                val mark = TimeSource.Monotonic.markNow()
                controller.onDragMoveAttempt(Squares.parse("e4"), Squares.parse("d5"))
                assertEquals(1, controller.ui.value.uciHistory.size)

                // Immediately skip the ongoing 1.96s Ronin duel wait
                delay(60L)
                controller.skipActiveCaptureAnimation()

                var replied = false
                repeat(45) {
                    if (controller.ui.value.uciHistory.size >= 2) {
                        replied = true
                        return@repeat
                    }
                    delay(20L)
                }
                val elapsedMs = mark.elapsedNow().inWholeMilliseconds
                assertTrue(replied, "Engine should reply after skipping capture duel")
                assertTrue(
                    elapsedMs < 1_300L,
                    "Skipping Ronin duel should wake the 1,960 ms pacing wait immediately (took ${elapsedMs}ms)",
                )
            } finally {
                controller.dispose()
                controllerScope.cancel()
            }
        }
    }

    @Test
    fun commentaryNeverPromotesUntaggedInitialWhisperAndTransitionsAtomically() = runTest {
        withContext(Dispatchers.Default) {
            val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val controller = createTestController(controllerScope)
            try {
                // Réti's 1921 study starts with an untagged initial whisper
                controller.startReti1921Study()
                assertNotNull(controller.ui.value.moveComment)
                assertNull(controller.ui.value.moveCommentTag)

                // Human plays 1. Kg7! -> move 1 commentary must NOT promote the untagged initial whisper
                controller.onDragMoveAttempt(Squares.parse("h8"), Squares.parse("g7"))
                var sawMove1 = false
                repeat(50) {
                    if (controller.ui.value.moveCommentTag == "Your move · Kg7") {
                        sawMove1 = true
                        return@repeat
                    }
                    delay(15L)
                }
                assertTrue(sawMove1, "Move 1 commentary should populate for 1. Kg7")
                assertNull(
                    controller.ui.value.previousMoveComment,
                    "Untagged pre-game whisper must not become a tagless Previous page",
                )

                // Wait for computer's Move 2 reply and its commentary
                var sawReplyCommentary = false
                repeat(120) {
                    val st = controller.ui.value
                    if (st.uciHistory.size == 2 && st.moveCommentTag?.startsWith("Reti · ") == true) {
                        sawReplyCommentary = true
                        return@repeat
                    }
                    delay(20L)
                }
                assertTrue(sawReplyCommentary, "Computer reply commentary should arrive cleanly")
                val afterReply = controller.ui.value
                assertTrue(afterReply.viewingPreviousComment, "Should stay on human's move after fast computer reply")
                assertEquals("Your move · Kg7", afterReply.previousMoveCommentTag)
                assertNotNull(afterReply.previousMoveComment)
                assertTrue(afterReply.canSwipeToPreviousComment)

                // Play human's Move 3 -> should atomically promote computer's Move 2 to Previous and show Move 3
                val replyTag = afterReply.moveCommentTag
                val move3 = MoveGen.legalMoves(afterReply.board).first { it.from == Squares.parse("g7") }
                controller.onDragMoveAttempt(move3.from, move3.to)
                var sawMove3 = false
                repeat(60) {
                    val st = controller.ui.value
                    if (st.uciHistory.size == 3 && st.moveCommentTag?.startsWith("Your move · ") == true) {
                        sawMove3 = true
                        return@repeat
                    }
                    delay(15L)
                }
                assertTrue(sawMove3, "Move 3 commentary should arrive cleanly")
                val afterMove3 = controller.ui.value
                assertFalse(afterMove3.viewingPreviousComment)
                assertEquals(replyTag, afterMove3.previousMoveCommentTag)
                assertNotNull(afterMove3.previousMoveComment)
            } finally {
                controller.dispose()
                controllerScope.cancel()
            }
        }
    }

    @Test
    fun followingCoachingHintShowsAiReplyCommentaryInsteadOfRedundantHintMove() = runTest {
        withContext(Dispatchers.Default) {
            val controllerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val controller = createTestController(controllerScope)
            try {
                controller.setCoachingHints(true)
                controller.startNewGame(
                    mode = GameMode.VS_COMPUTER,
                    sidePreference = SidePreference.WHITE,
                    difficulty = Difficulty.SPROUT,
                    clockPreset = ClockPreset.UNTIMED,
                    persist = false,
                )

                // 1. Request a Coaching Hint on Move 1 and FOLLOW it
                controller.requestCoachingHint()
                var hint = controller.ui.value.coachingHint
                repeat(80) {
                    if (hint != null) return@repeat
                    delay(15L)
                    hint = controller.ui.value.coachingHint
                }
                assertNotNull(hint, "Coaching hint should be generated on Move 1")

                controller.onDragMoveAttempt(hint!!.from, hint!!.to)
                // While AI is thinking, we must NOT show a redundant commentary card for the hinted move
                delay(40L)
                assertNull(
                    controller.ui.value.moveCommentTag,
                    "Following a hint must not generate redundant Move 1 commentary",
                )

                // Wait for AI's Move 2 reply and its commentary
                var sawAiReply = false
                repeat(120) {
                    val st = controller.ui.value
                    if (st.uciHistory.size == 2 && st.moveCommentTag != null) {
                        sawAiReply = true
                        return@repeat
                    }
                    delay(20L)
                }
                assertTrue(sawAiReply, "AI reply commentary should populate after following a hint")
                val afterHintReply = controller.ui.value
                assertFalse(
                    afterHintReply.viewingPreviousComment,
                    "After following a hint, commentary must show the AI's latest reply rather than staying on the hinted move",
                )
                assertTrue(
                    afterHintReply.moveCommentTag?.startsWith("Your move") == false,
                    "Visible latest commentary tag should belong to the AI move (got ${afterHintReply.moveCommentTag})",
                )

                // 2. Request a Coaching Hint on Move 3 and play a DIFFERENT move -> normal stay-on-human-move behavior
                controller.requestCoachingHint()
                var hint3 = controller.ui.value.coachingHint
                repeat(80) {
                    if (hint3 != null) return@repeat
                    delay(15L)
                    hint3 = controller.ui.value.coachingHint
                }
                assertNotNull(hint3, "Coaching hint should be generated on Move 3")

                val altMove = MoveGen.legalMoves(controller.ui.value.board)
                    .first { it.from != hint3!!.from || it.to != hint3!!.to }
                val altSan = MoveGen.toSan(controller.ui.value.board, altMove)
                controller.onDragMoveAttempt(altMove.from, altMove.to)

                var sawAiReply4 = false
                repeat(120) {
                    val st = controller.ui.value
                    if (st.uciHistory.size == 4 && st.previousMoveCommentTag == "Your move · $altSan") {
                        sawAiReply4 = true
                        return@repeat
                    }
                    delay(20L)
                }
                assertTrue(sawAiReply4, "Ignoring a hint should still comment on the player's alternative move")
                assertTrue(
                    controller.ui.value.viewingPreviousComment,
                    "When the player plays a different move from the hint, commentary should still pause on their move",
                )
            } finally {
                controller.dispose()
                controllerScope.cancel()
            }
        }
    }

    private fun createTestController(scope: CoroutineScope): RetiGameController = RetiGameController(
        scope = scope,
        store = RetiGameStore(InMemoryKeyValueStorage()),
        soundEngine = NoOpSoundPlayer,
        haptics = NoOpHapticsController,
        maiaModelRunner = NullMaiaModelRunner,
    )

    private class InMemoryKeyValueStorage : KeyValueStorage {
        private val strings = HashMap<String, String>()
        private val booleans = HashMap<String, Boolean>()
        private val sets = HashMap<String, Set<String>>()

        override fun getString(key: String, default: String?): String? = strings[key] ?: default
        override fun getBoolean(key: String, default: Boolean): Boolean = booleans[key] ?: default
        override fun getStringSet(key: String): Set<String> = sets[key].orEmpty()
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun putStringSet(key: String, value: Set<String>) { sets[key] = value }
        override fun remove(key: String) {
            strings.remove(key)
            booleans.remove(key)
            sets.remove(key)
        }
        override fun edit(block: KeyValueEditor.() -> Unit) {
            block(object : KeyValueEditor {
                override fun putString(key: String, value: String) { strings[key] = value }
                override fun putBoolean(key: String, value: Boolean) { booleans[key] = value }
                override fun putStringSet(key: String, value: Set<String>) { sets[key] = value }
                override fun remove(key: String) = this@InMemoryKeyValueStorage.remove(key)
            })
        }
    }

    private object NoOpSoundPlayer : SoundPlayer {
        override fun playMove(profile: SoundProfile, enabled: Boolean) = Unit
        override fun playCapture(profile: SoundProfile, enabled: Boolean, attackerType: PieceType?) = Unit
        override fun playCastle(enabled: Boolean) = Unit
        override fun playCheck(enabled: Boolean) = Unit
        override fun playGameOver(isDraw: Boolean, enabled: Boolean, profile: SoundProfile?, isDefeat: Boolean, isCheckmate: Boolean) = Unit
        override fun playLowTimeTick(enabled: Boolean) = Unit
        override fun playCeremony(profile: SoundProfile, isFirst: Boolean, isLast: Boolean, enabled: Boolean) = Unit
        override fun release() = Unit
    }

    private object NoOpHapticsController : HapticsController {
        override fun onPickup(enabled: Boolean) = Unit
        override fun onMove(enabled: Boolean) = Unit
        override fun onCapture(enabled: Boolean) = Unit
        override fun onFableFight(enabled: Boolean) = Unit
        override fun onRoninDuel(enabled: Boolean) = Unit
        override fun onCeremonyTriumph(enabled: Boolean) = Unit
        override fun onCeremonyLastPlace(enabled: Boolean) = Unit
        override fun onCheck(enabled: Boolean) = Unit
    }

    private object NullMaiaModelRunner : MaiaModelRunner {
        override suspend fun runInference(tokens: FloatArray, eloSelf: Float, eloOppo: Float): MaiaRawOutput? = null
        override fun close() = Unit
    }
}
