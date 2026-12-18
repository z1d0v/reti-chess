package com.reti.app.chess

import com.reti.app.data.ClockPreset
import com.reti.app.data.GameMode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TournamentTest {

    @Test
    fun roundRobinAndDoubleRoundRobinScheduleAllUniquePairs() {
        val roster = TournamentEngine.buildRoster(
            humanNames = listOf("You"),
            botCounts = mapOf(Difficulty.SPROUT to 1, Difficulty.CASUAL to 2),
        )
        assertEquals(4, roster.size)
        assertEquals(listOf("You", "Sprout", "Casual I", "Casual II"), roster.map { it.name })

        val rr = TournamentEngine.createTournament(
            id = "t1",
            format = TournamentFormat.ROUND_ROBIN,
            clockPreset = ClockPreset.BLITZ_5_0,
            twoPlayerMode = GameMode.PASS_AND_PLAY,
            players = roster,
        )
        assertEquals(6, rr.matches.size)
        val unorderedPairs = rr.matches.map { setOf(it.whiteId, it.blackId) }.toSet()
        assertEquals(6, unorderedPairs.size)

        val drr = TournamentEngine.createTournament(
            id = "t2",
            format = TournamentFormat.DOUBLE_ROUND_ROBIN,
            clockPreset = ClockPreset.UNTIMED,
            twoPlayerMode = GameMode.TABLETOP,
            players = roster,
        )
        assertEquals(12, drr.matches.size)
        val orderedPairs = drr.matches.map { it.whiteId to it.blackId }.toSet()
        assertEquals(12, orderedPairs.size)
    }

    @Test
    fun standingsUsePointsAndSonnebornBergerTiebreaker() {
        val roster = TournamentEngine.buildRoster(
            humanNames = listOf("Alice", "Bob"),
            botCounts = mapOf(Difficulty.CASUAL to 1),
        )
        var t = TournamentEngine.createTournament(
            id = "t3",
            format = TournamentFormat.ROUND_ROBIN,
            clockPreset = ClockPreset.UNTIMED,
            twoPlayerMode = GameMode.PASS_AND_PLAY,
            players = roster,
        )
        // Alice beats Bob, Bob draws Casual, Casual loses to Alice -> Alice 2, Bob 0.5, Casual 0.5
        for (m in t.matches) {
            val res = when {
                m.whiteId == "h_1" -> MatchResult.WHITE_WIN
                m.blackId == "h_1" -> MatchResult.BLACK_WIN
                else -> MatchResult.DRAW
            }
            t = TournamentEngine.recordMatchResult(t, m.id, res, moveCount = 30, summary = "Checkmate")
        }
        assertTrue(t.isFinished)
        assertEquals("h_1", t.championId)
        val standings = TournamentEngine.computeStandings(t)
        assertEquals("Alice", standings[0].player.name)
        assertEquals("2", standings[0].formattedPoints())
        assertEquals("0½", standings[1].formattedPoints())
    }

    @Test
    fun knockoutDrawCreatesTiebreakAndAdvancesToChampion() {
        val roster = TournamentEngine.buildRoster(
            humanNames = listOf("You"),
            botCounts = mapOf(Difficulty.SPROUT to 1, Difficulty.CASUAL to 1, Difficulty.CLUB to 1),
        )
        assertNotNull(TournamentEngine.validateSetup(roster.take(3), TournamentFormat.KNOCKOUT))
        assertNull(TournamentEngine.validateSetup(roster, TournamentFormat.KNOCKOUT))

        var t = TournamentEngine.createTournament(
            id = "ko1",
            format = TournamentFormat.KNOCKOUT,
            clockPreset = ClockPreset.BLITZ_3_2,
            twoPlayerMode = GameMode.PASS_AND_PLAY,
            players = roster,
            random = Random(42),
        )
        assertEquals(2, t.matches.size)
        val sf0 = t.matches[0]
        val sf1 = t.matches[1]

        // Semifinal 0 ends in a draw -> must spawn a color-swapped tiebreak rematch!
        t = TournamentEngine.recordMatchResult(t, sf0.id, MatchResult.DRAW, moveCount = 45, summary = "Stalemate")
        assertEquals(3, t.matches.size)
        val tb = t.matches.last()
        assertTrue(tb.isTiebreak)
        assertEquals(sf0.blackId, tb.whiteId)
        assertEquals(sf0.whiteId, tb.blackId)
        assertFalse(t.isFinished)

        // Resolve tiebreak + semifinal 1 -> must create Round 2 Final!
        t = TournamentEngine.recordMatchResult(t, tb.id, MatchResult.WHITE_WIN, moveCount = 32, summary = "Checkmate")
        t = TournamentEngine.recordMatchResult(t, sf1.id, MatchResult.BLACK_WIN, moveCount = 29, summary = "Checkmate")
        val finalMatch = t.matches.firstOrNull { it.round == 2 }
        assertNotNull("Expected Final match to be generated", finalMatch)
        assertEquals(tb.whiteId, finalMatch!!.whiteId)
        assertEquals(sf1.blackId, finalMatch.blackId)

        // Finish Final -> crown champion!
        t = TournamentEngine.recordMatchResult(t, finalMatch.id, MatchResult.WHITE_WIN, moveCount = 41, summary = "Checkmate")
        assertTrue(t.isFinished)
        assertEquals(tb.whiteId, t.championId)
    }

    @Test
    fun realBackgroundBotMatchCompletesCleanly() = runBlocking {
        // Fast pure-Kotlin bot engine plays a genuine game start to finish
        val fastEngine = KotlinChessEngine(Random(99), fastBackgroundMode = true)
        val result = TournamentEngine.playRealBotMatch(
            whiteDifficulty = Difficulty.CLUB,
            blackDifficulty = Difficulty.SPROUT,
            engine = fastEngine,
            maxPlies = 120,
        )
        assertTrue("Expected real moves played", result.moveCount >= 4)
        assertNotNull(result.summary)
    }
}
