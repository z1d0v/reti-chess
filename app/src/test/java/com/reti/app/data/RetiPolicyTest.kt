package com.reti.app.data

import com.reti.app.audio.RetiSoundSynth
import com.reti.app.chess.BoardState
import com.reti.app.chess.ClockPreset
import com.reti.app.chess.Difficulty
import com.reti.app.chess.GameMode
import com.reti.app.chess.GameOutcome
import com.reti.app.chess.GameRules
import com.reti.app.chess.MatchResult
import com.reti.app.chess.MoveGen
import com.reti.app.chess.PuzzleCatalog
import com.reti.app.chess.Side
import com.reti.app.chess.TournamentEngine
import com.reti.app.chess.TournamentFormat
import com.reti.app.theme.AppIconAliases
import com.reti.app.theme.ChessSetId
import com.reti.app.theme.ChessSets
import com.reti.app.ui.CeremonyTier
import com.reti.app.ui.GameEndKind
import com.reti.app.ui.GameUiState
import com.reti.app.ui.resolveGameEndAnimation
import com.reti.app.ui.resolveTournamentCeremony
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RetiPolicyTest {

    @Test
    fun undoStrictlyDisabledInPlayerToPlayerTournamentAndPuzzleModes() {
        assertTrue(GameMode.VS_COMPUTER.allowsUndo)
        assertFalse(GameMode.PASS_AND_PLAY.allowsUndo)
        assertFalse(GameMode.TABLETOP.allowsUndo)

        val casualState = GameUiState(mode = GameMode.VS_COMPUTER)
        assertTrue(casualState.allowsUndo)

        val roster = TournamentEngine.buildRoster(listOf("You"), mapOf(Difficulty.CASUAL to 2))
        val tournament = TournamentEngine.createTournament(
            id = "t_policy",
            format = TournamentFormat.ROUND_ROBIN,
            clockPreset = ClockPreset.UNTIMED,
            twoPlayerMode = GameMode.PASS_AND_PLAY,
            players = roster,
        )
        val tourneyState = GameUiState(
            mode = GameMode.VS_COMPUTER,
            tournament = tournament,
            activeTournamentMatchId = tournament.matches.first().id,
        )
        assertTrue(tourneyState.isTournamentMatch)
        assertFalse(tourneyState.allowsUndo)
        assertFalse(tourneyState.canUndo)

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
        // Off by default in settings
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

        val roster = TournamentEngine.buildRoster(listOf("You"), mapOf(Difficulty.CASUAL to 2))
        val t = TournamentEngine.createTournament("t_hint", TournamentFormat.ROUND_ROBIN, ClockPreset.UNTIMED, GameMode.PASS_AND_PLAY, roster)
        assertFalse(
            GameUiState(
                settings = enabled,
                mode = GameMode.VS_COMPUTER,
                tournament = t,
                activeTournamentMatchId = t.matches.first().id,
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
    fun allFiveSetsExistWithRoninBeforeFableAndDistinctLauncherIcons() {
        assertEquals(
            listOf(ChessSetId.MODERN, ChessSetId.WASHI, ChessSetId.WALNUT, ChessSetId.RONIN, ChessSetId.FABLE),
            ChessSets.ALL.map { it.id },
        )
        assertFalse("Ronin should be a light sunlit emerald courtyard table", ChessSets.RONIN.isDark)
        assertEquals("Legacy saved citadel IDs migrate cleanly to Ronin", ChessSetId.RONIN, ChessSetId.fromId("citadel"))
        assertEquals("Removed legacy IDs fall back gracefully to Modern", ChessSetId.MODERN, ChessSetId.fromId("sage-bureau"))
        assertEquals("Removed legacy IDs fall back gracefully to Modern", ChessSetId.MODERN, ChessSetId.fromId("atlas-liner"))

        val fightSets = ChessSets.ALL.filter { it.id.hasFightAnimation }.map { it.id }
        assertEquals(listOf(ChessSetId.RONIN, ChessSetId.FABLE), fightSets)

        val aliases = ChessSetId.entries.map { AppIconAliases.aliasName(it, matchTableIcon = true) }.toSet()
        assertEquals(5, aliases.size)
        assertEquals(
            AppIconAliases.aliasName(ChessSetId.MODERN, matchTableIcon = true),
            AppIconAliases.aliasName(ChessSetId.RONIN, matchTableIcon = false),
        )
    }

    @Test
    fun tournamentCeremonyResolvesFirstPodiumAndLastPlaceAccurately() {
        // 3-player RR: You vs 2 bots -> 1st = FIRST, 3rd (out of 3) = LAST!
        val roster3 = TournamentEngine.buildRoster(listOf("You"), mapOf(Difficulty.SPROUT to 2))
        var tWin = TournamentEngine.createTournament("t_win", TournamentFormat.ROUND_ROBIN, ClockPreset.UNTIMED, GameMode.PASS_AND_PLAY, roster3)
        assertNull("Unfinished tournament must not trigger ceremony", resolveTournamentCeremony(tWin, ChessSetId.RONIN, 1L))

        val humanId = roster3.first { it.isHuman }.id
        for (m in tWin.matches) {
            val res = when {
                m.whiteId == humanId -> MatchResult.WHITE_WIN
                m.blackId == humanId -> MatchResult.BLACK_WIN
                else -> MatchResult.DRAW
            }
            tWin = TournamentEngine.recordMatchResult(tWin, m.id, res, 24, "Checkmate")
        }
        assertTrue(tWin.isFinished)
        val firstCeremony = resolveTournamentCeremony(tWin, ChessSetId.RONIN, 1L)
        assertNotNull(firstCeremony)
        assertEquals(CeremonyTier.FIRST, firstCeremony!!.tier)
        assertEquals(1, firstCeremony.rank)

        // Human loses every game -> dead last!
        var tLast = TournamentEngine.createTournament("t_last", TournamentFormat.ROUND_ROBIN, ClockPreset.UNTIMED, GameMode.PASS_AND_PLAY, roster3)
        for (m in tLast.matches) {
            val res = when {
                m.whiteId == humanId -> MatchResult.BLACK_WIN
                m.blackId == humanId -> MatchResult.WHITE_WIN
                else -> MatchResult.DRAW
            }
            tLast = TournamentEngine.recordMatchResult(tLast, m.id, res, 20, "Checkmate")
        }
        assertTrue(tLast.isFinished)
        val lastCeremony = resolveTournamentCeremony(tLast, ChessSetId.FABLE, 2L)
        assertNotNull(lastCeremony)
        assertEquals(CeremonyTier.LAST, lastCeremony!!.tier)
        assertEquals(3, lastCeremony.rank)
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
        assertEquals(GameEndKind.VICTORY, winVsAi!!.kind)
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
        assertEquals(GameEndKind.DEFEAT, lossVsAi!!.kind)
        assertEquals(Side.BLACK, lossVsAi.winnerSide)
        assertFalse(lossVsAi.isCheckmate)

        // Local 2-player checkmate always celebrates the victorious side
        val localWin = resolveGameEndAnimation(
            GameOutcome.BLACK_WINS_CHECKMATE,
            GameMode.PASS_AND_PLAY,
            Side.WHITE,
            ChessSetId.WASHI,
            4L,
        )
        assertNotNull(localWin)
        assertEquals(GameEndKind.VICTORY, localWin!!.kind)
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
        assertEquals(GameEndKind.DRAW, draw!!.kind)
        assertNull(draw.winnerSide)
        assertFalse(draw.isCheckmate)
    }

    @Test
    fun resignationPolicyOutcomeAndAnimationWorkAcrossModes() {
        // Resignation allowed in live non-puzzle games; disabled in puzzles and finished games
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

        // Outcome metadata & PGN result
        assertEquals("White wins", GameOutcome.WHITE_WINS_RESIGNATION.title())
        assertEquals("By resignation", GameOutcome.WHITE_WINS_RESIGNATION.subtitle())
        assertEquals("1-0", GameOutcome.WHITE_WINS_RESIGNATION.pgnResult)
        assertEquals("Black wins", GameOutcome.BLACK_WINS_RESIGNATION.title())
        assertEquals("By resignation", GameOutcome.BLACK_WINS_RESIGNATION.subtitle())
        assertEquals("0-1", GameOutcome.BLACK_WINS_RESIGNATION.pgnResult)

        // End-of-game animation resolves DEFEAT vs AI and VICTORY for opponent in local 2-player
        val resignVsAi = resolveGameEndAnimation(
            GameOutcome.BLACK_WINS_RESIGNATION,
            GameMode.VS_COMPUTER,
            Side.WHITE,
            ChessSetId.WALNUT,
            6L,
        )
        assertNotNull(resignVsAi)
        assertEquals(GameEndKind.DEFEAT, resignVsAi!!.kind)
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
        assertEquals(GameEndKind.VICTORY, resignLocal!!.kind)
        assertEquals(Side.WHITE, resignLocal.winnerSide)
        assertFalse(resignLocal.isCheckmate)
    }

    @Test
    fun pgnExportAndReti1921StudyMoveLegality() {
        val study = BoardState.RETI_1921_STUDY
        val kg7 = MoveGen.parseUci(study, "h8g7")
        assertNotNull("1. Kg7! must be legal in the 1921 Réti Study", kg7)
        assertEquals("Kg7", MoveGen.toSan(study, kg7!!))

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
    fun retiGameStorePreservesLegacyJsonSchemaAndRoundTripsCleanly() {
        // Legacy v1.0.1 JSON format (using .id for mode/difficulty/clockPreset and .name for Sides)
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
              "resignedWinner": "WHITE"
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

        val roundTripped = RetiGameStore.decodeSnapshot(RetiGameStore.encodeSnapshot(decoded))
        assertEquals(decoded, roundTripped)

        // Tournament round-trip
        val roster = TournamentEngine.buildRoster(listOf("You"), mapOf(Difficulty.CASUAL to 2))
        val tournament = TournamentEngine.createTournament(
            id = "t_json_test",
            format = TournamentFormat.ROUND_ROBIN,
            clockPreset = ClockPreset.BLITZ_3_2,
            twoPlayerMode = GameMode.TABLETOP,
            players = roster,
        )
        val decodedTournament = RetiGameStore.decodeTournament(RetiGameStore.encodeTournament(tournament))
        assertEquals(tournament, decodedTournament)
    }

    @Test
    fun pureKotlinSoundSynthProducesValidRiffWavBytes() {
        val pcm = RetiSoundSynth.synthTap(540.0, 1180.0, 0.05, noise = 0.14)
        val wav = RetiSoundSynth.encodeWavBytes(pcm)
        assertEquals(44 + pcm.size * 2, wav.size)
        assertEquals("RIFF", wav.copyOfRange(0, 4).decodeToString())
        assertEquals("WAVE", wav.copyOfRange(8, 12).decodeToString())
        assertEquals("data", wav.copyOfRange(36, 40).decodeToString())
    }
}
