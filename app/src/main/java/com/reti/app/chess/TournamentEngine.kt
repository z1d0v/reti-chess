package com.reti.app.chess

import com.reti.app.data.ClockPreset
import com.reti.app.data.GameMode
import kotlin.random.Random

/**
 * Pure-Kotlin tournament scheduler, FIDE standings + Sonneborn-Berger calculator,
 * Knockout bracket manager (with automatic draw tiebreak rematches), and fast
 * real-game bot-vs-bot match runner.
 */
object TournamentEngine {

    const val MIN_PLAYERS = 3
    const val MAX_PLAYERS = 8

    private val ROMAN = arrayOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII")

    /** Builds a clean, uniquely named participant roster from human names and per-tier bot counts. */
    fun buildRoster(
        humanNames: List<String>,
        botCounts: Map<Difficulty, Int>,
    ): List<TournamentPlayer> {
        val players = ArrayList<TournamentPlayer>()
        val hCount = humanNames.size
        humanNames.forEachIndexed { idx, rawName ->
            val trimmed = rawName.trim()
            val name = when {
                trimmed.isNotEmpty() -> trimmed
                hCount == 1 -> "You"
                else -> "Player ${idx + 1}"
            }
            players.add(
                TournamentPlayer(
                    id = "h_${idx + 1}",
                    name = name,
                    isHuman = true,
                    difficulty = null,
                ),
            )
        }
        for (diff in Difficulty.entries) {
            val count = (botCounts[diff] ?: 0).coerceAtLeast(0)
            for (i in 0 until count) {
                val label = if (count == 1) diff.label else "${diff.label} ${ROMAN.getOrElse(i) { "${i + 1}" }}"
                players.add(
                    TournamentPlayer(
                        id = "b_${diff.id}_${i + 1}",
                        name = label,
                        isHuman = false,
                        difficulty = diff,
                    ),
                )
            }
        }
        return players
    }

    /** Validates roster size for a given tournament format; returns null if valid, else a short reason. */
    fun validateSetup(
        players: List<TournamentPlayer>,
        format: TournamentFormat,
    ): String? {
        val humanCount = players.count { it.isHuman }
        if (humanCount < 1) return "Add at least 1 human player"
        return when (format) {
            TournamentFormat.ROUND_ROBIN, TournamentFormat.DOUBLE_ROUND_ROBIN -> {
                when {
                    players.size < MIN_PLAYERS -> "Add at least $MIN_PLAYERS total players"
                    players.size > MAX_PLAYERS -> "At most $MAX_PLAYERS total players"
                    else -> null
                }
            }
            TournamentFormat.KNOCKOUT -> {
                if (players.size != 4 && players.size != 8) {
                    "Knockout requires exactly 4 or 8 total players"
                } else {
                    null
                }
            }
        }
    }

    /** Estimates total scheduled games for live preview in the setup sheet. */
    fun scheduledGameCount(playerCount: Int, format: TournamentFormat): Int = when (format) {
        TournamentFormat.ROUND_ROBIN -> (playerCount * (playerCount - 1)) / 2
        TournamentFormat.DOUBLE_ROUND_ROBIN -> playerCount * (playerCount - 1)
        TournamentFormat.KNOCKOUT -> (playerCount - 1).coerceAtLeast(0)
    }

    /** Creates a new tournament with fair color-alternating pairings. */
    fun createTournament(
        id: String,
        format: TournamentFormat,
        clockPreset: ClockPreset,
        twoPlayerMode: GameMode,
        players: List<TournamentPlayer>,
        random: Random = Random.Default,
    ): TournamentState {
        require(validateSetup(players, format) == null) {
            validateSetup(players, format) ?: "Invalid tournament setup"
        }
        val safeTwoPlayer = if (twoPlayerMode.isTwoPlayer) twoPlayerMode else GameMode.PASS_AND_PLAY
        val initialMatches = when (format) {
            TournamentFormat.ROUND_ROBIN -> generateBergerRounds(players, doubleRound = false)
            TournamentFormat.DOUBLE_ROUND_ROBIN -> generateBergerRounds(players, doubleRound = true)
            TournamentFormat.KNOCKOUT -> generateKnockoutRoundOne(players, random)
        }
        return TournamentState(
            id = id,
            format = format,
            clockPreset = clockPreset,
            twoPlayerMode = safeTwoPlayer,
            players = players,
            matches = initialMatches,
        )
    }

    /**
     * Standard Circle / Berger algorithm producing balanced rounds where each player alternates
     * White and Black as evenly as possible.
     */
    private fun generateBergerRounds(
        players: List<TournamentPlayer>,
        doubleRound: Boolean,
    ): List<TournamentMatch> {
        val ids = players.map { it.id }.toMutableList()
        if (ids.size % 2 == 1) ids.add("BYE")
        val n = ids.size
        val roundsPerCycle = n - 1
        val half = n / 2

        val firstCycle = ArrayList<TournamentMatch>()
        val ring = ids.toMutableList()
        var matchSeq = 1

        for (r in 0 until roundsPerCycle) {
            val roundNum = r + 1
            for (i in 0 until half) {
                val a = ring[i]
                val b = ring[n - 1 - i]
                if (a == "BYE" || b == "BYE") continue
                // Alternate colors cleanly by round & pairing parity
                val swap = if (i == 0) (r % 2 == 1) else ((r + i) % 2 == 0)
                val white = if (swap) b else a
                val black = if (swap) a else b
                firstCycle.add(
                    TournamentMatch(
                        id = "m_${matchSeq++}",
                        round = roundNum,
                        bracketSlot = i,
                        whiteId = white,
                        blackId = black,
                    ),
                )
            }
            // Rotate ring keeping ring[0] anchored
            val last = ring.removeAt(n - 1)
            ring.add(1, last)
        }

        if (!doubleRound) return firstCycle

        val all = ArrayList<TournamentMatch>(firstCycle.size * 2)
        all.addAll(firstCycle)
        for (m in firstCycle) {
            all.add(
                TournamentMatch(
                    id = "m_${matchSeq++}",
                    round = m.round + roundsPerCycle,
                    bracketSlot = m.bracketSlot,
                    whiteId = m.blackId,
                    blackId = m.whiteId,
                ),
            )
        }
        return all
    }

    private fun generateKnockoutRoundOne(
        players: List<TournamentPlayer>,
        random: Random,
    ): List<TournamentMatch> {
        val shuffled = players.shuffled(random)
        val matches = ArrayList<TournamentMatch>(shuffled.size / 2)
        for (slot in 0 until shuffled.size / 2) {
            matches.add(
                TournamentMatch(
                    id = "ko_r1_s$slot",
                    round = 1,
                    bracketSlot = slot,
                    whiteId = shuffled[slot * 2].id,
                    blackId = shuffled[slot * 2 + 1].id,
                ),
            )
        }
        return matches
    }

    /** Records a completed match result and advances Knockout brackets / championship state cleanly. */
    fun recordMatchResult(
        state: TournamentState,
        matchId: String,
        result: MatchResult,
        moveCount: Int,
        summary: String,
    ): TournamentState {
        val updated = state.matches.map { m ->
            if (m.id == matchId) {
                m.copy(
                    status = MatchStatus.COMPLETED,
                    result = result,
                    moveCount = moveCount,
                    summary = summary,
                )
            } else {
                m
            }
        }.toMutableList()

        val completedMatch = updated.firstOrNull { it.id == matchId }
        val clearedActive = if (state.activeMatchId == matchId) null else state.activeMatchId

        if (state.format == TournamentFormat.KNOCKOUT && completedMatch != null) {
            // 1. Knockout draw -> automatic tiebreak rematch with swapped colors in same bracket slot!
            if (result == MatchResult.DRAW) {
                val tbIndex = updated.count { it.round == completedMatch.round && it.bracketSlot == completedMatch.bracketSlot }
                updated.add(
                    TournamentMatch(
                        id = "ko_r${completedMatch.round}_s${completedMatch.bracketSlot}_tb$tbIndex",
                        round = completedMatch.round,
                        bracketSlot = completedMatch.bracketSlot,
                        whiteId = completedMatch.blackId,
                        blackId = completedMatch.whiteId,
                        isTiebreak = true,
                    ),
                )
                return state.copy(matches = updated, activeMatchId = clearedActive)
            }

            // 2. Check if the entire current Knockout round has decisive winners for every slot
            val round = completedMatch.round
            val slotsInRound = state.players.size / (1 shl round)
            val winnersBySlot = HashMap<Int, String>()
            for (slot in 0 until slotsInRound) {
                val slotMatches = updated.filter { it.round == round && it.bracketSlot == slot }
                val decisive = slotMatches.lastOrNull { it.status == MatchStatus.COMPLETED && it.winnerId() != null }
                if (decisive != null) {
                    winnersBySlot[slot] = decisive.winnerId()!!
                }
            }

            if (winnersBySlot.size == slotsInRound) {
                if (slotsInRound == 1) {
                    // Final finished -> crown the champion!
                    return state.copy(
                        matches = updated,
                        activeMatchId = clearedActive,
                        championId = winnersBySlot[0],
                        isFinished = true,
                    )
                }
                // Advance winners to next bracket round if not already created
                val nextRound = round + 1
                val alreadyCreated = updated.any { it.round == nextRound }
                if (!alreadyCreated) {
                    for (nextSlot in 0 until slotsInRound / 2) {
                        val w1 = winnersBySlot[nextSlot * 2]!!
                        val w2 = winnersBySlot[nextSlot * 2 + 1]!!
                        updated.add(
                            TournamentMatch(
                                id = "ko_r${nextRound}_s$nextSlot",
                                round = nextRound,
                                bracketSlot = nextSlot,
                                whiteId = w1,
                                blackId = w2,
                            ),
                        )
                    }
                }
            }
            return state.copy(matches = updated, activeMatchId = clearedActive)
        }

        // Round Robin / Double RR completion check
        val allDone = updated.all { it.status == MatchStatus.COMPLETED }
        val nextState = state.copy(
            matches = updated,
            activeMatchId = clearedActive,
            isFinished = allDone,
        )
        if (!allDone) return nextState
        val topPlayerId = computeStandings(nextState).firstOrNull()?.player?.id
        return nextState.copy(championId = topPlayerId)
    }

    /** Computes sorted FIDE standings (Points -> Sonneborn-Berger -> Wins -> Name). */
    fun computeStandings(state: TournamentState): List<StandingRow> {
        val played = HashMap<String, Int>()
        val wins = HashMap<String, Int>()
        val draws = HashMap<String, Int>()
        val losses = HashMap<String, Int>()
        val halfPts = HashMap<String, Int>()

        for (p in state.players) {
            played[p.id] = 0
            wins[p.id] = 0
            draws[p.id] = 0
            losses[p.id] = 0
            halfPts[p.id] = 0
        }

        val completed = state.matches.filter { it.status == MatchStatus.COMPLETED && it.result != null }
        for (m in completed) {
            played[m.whiteId] = (played[m.whiteId] ?: 0) + 1
            played[m.blackId] = (played[m.blackId] ?: 0) + 1
            when (m.result!!) {
                MatchResult.WHITE_WIN -> {
                    wins[m.whiteId] = (wins[m.whiteId] ?: 0) + 1
                    losses[m.blackId] = (losses[m.blackId] ?: 0) + 1
                    halfPts[m.whiteId] = (halfPts[m.whiteId] ?: 0) + 2
                }
                MatchResult.BLACK_WIN -> {
                    wins[m.blackId] = (wins[m.blackId] ?: 0) + 1
                    losses[m.whiteId] = (losses[m.whiteId] ?: 0) + 1
                    halfPts[m.blackId] = (halfPts[m.blackId] ?: 0) + 2
                }
                MatchResult.DRAW -> {
                    draws[m.whiteId] = (draws[m.whiteId] ?: 0) + 1
                    draws[m.blackId] = (draws[m.blackId] ?: 0) + 1
                    halfPts[m.whiteId] = (halfPts[m.whiteId] ?: 0) + 1
                    halfPts[m.blackId] = (halfPts[m.blackId] ?: 0) + 1
                }
            }
        }

        // Sonneborn-Berger (in quarter-points: 2 * oppHalfPts on win, 1 * oppHalfPts on draw)
        val sbQuarter = HashMap<String, Int>()
        for (p in state.players) sbQuarter[p.id] = 0
        for (m in completed) {
            val wScore = halfPts[m.whiteId] ?: 0
            val bScore = halfPts[m.blackId] ?: 0
            when (m.result!!) {
                MatchResult.WHITE_WIN -> sbQuarter[m.whiteId] = (sbQuarter[m.whiteId] ?: 0) + 2 * bScore
                MatchResult.BLACK_WIN -> sbQuarter[m.blackId] = (sbQuarter[m.blackId] ?: 0) + 2 * wScore
                MatchResult.DRAW -> {
                    sbQuarter[m.whiteId] = (sbQuarter[m.whiteId] ?: 0) + bScore
                    sbQuarter[m.blackId] = (sbQuarter[m.blackId] ?: 0) + wScore
                }
            }
        }

        val sorted = state.players.map { p ->
            StandingRow(
                rank = 0,
                player = p,
                played = played[p.id] ?: 0,
                wins = wins[p.id] ?: 0,
                draws = draws[p.id] ?: 0,
                losses = losses[p.id] ?: 0,
                halfPoints = halfPts[p.id] ?: 0,
                sonnebornBergerQuarter = sbQuarter[p.id] ?: 0,
            )
        }.sortedWith(
            compareByDescending<StandingRow> { it.halfPoints }
                .thenByDescending { it.sonnebornBergerQuarter }
                .thenByDescending { it.wins }
                .thenBy { it.player.name },
        )

        return sorted.mapIndexed { idx, row -> row.copy(rank = idx + 1) }
    }

    /** Returns the next pending human-involved match (lowest round first), or null if none pending. */
    fun nextHumanMatch(state: TournamentState): TournamentMatch? =
        state.matches
            .filter { it.status == MatchStatus.PENDING && !state.isBotVsBot(it) }
            .minWithOrNull(compareBy<TournamentMatch> { it.round }.thenBy { it.bracketSlot })

    /** Returns all pending bot-vs-bot matches ready to run concurrently in the background. */
    fun pendingBotMatches(state: TournamentState): List<TournamentMatch> =
        state.matches.filter { it.status == MatchStatus.PENDING && state.isBotVsBot(it) }

    data class BotMatchOutcome(
        val result: MatchResult,
        val moveCount: Int,
        val summary: String,
    )

    /**
     * Plays a genuine chess game move-by-move between two computer tiers in the background.
     * Uses fast search budgets so each real game finishes in ~0.3–2.0 s without blocking the UI.
     */
    suspend fun playRealBotMatch(
        whiteDifficulty: Difficulty,
        blackDifficulty: Difficulty,
        engine: ChessEngine,
        evaluator: KotlinChessEngine = KotlinChessEngine(),
        maxPlies: Int = 180,
    ): BotMatchOutcome {
        var board = BoardState.INITIAL
        val uciMoves = ArrayList<String>(80)
        val hashCounts = HashMap<Long, Int>(128)
        hashCounts[board.zobristHash] = 1

        for (ply in 0 until maxPlies) {
            val legal = MoveGen.legalMoves(board)
            val repCount = hashCounts[board.zobristHash] ?: 1
            val outcome = GameRules.evaluateOutcome(board, repetitionCount = repCount, legalMoves = legal)
            if (outcome.isOver) {
                return outcomeToBotResult(outcome, (uciMoves.size + 1) / 2)
            }

            val diff = if (board.turn == Side.WHITE) whiteDifficulty else blackDifficulty
            val move = engine.chooseMove(
                state = board,
                playedUciMoves = uciMoves,
                initialFen = BoardState.INITIAL_FEN,
                difficulty = diff,
                positionHistoryHashes = hashCounts.keys,
            ) ?: legal.first()

            uciMoves.add(move.uci())
            board = MoveGen.applyMove(board, move)
            hashCounts[board.zobristHash] = (hashCounts[board.zobristHash] ?: 0) + 1
        }

        // Clean adjudication only if a long balanced endgame hits the 90-move ply ceiling
        val rawWhiteEval = if (board.turn == Side.WHITE) evaluator.evaluate(board) else -evaluator.evaluate(board)
        val moveNum = (uciMoves.size + 1) / 2
        return when {
            rawWhiteEval >= 220 -> BotMatchOutcome(MatchResult.WHITE_WIN, moveNum, "Adjudicated")
            rawWhiteEval <= -220 -> BotMatchOutcome(MatchResult.BLACK_WIN, moveNum, "Adjudicated")
            else -> BotMatchOutcome(MatchResult.DRAW, moveNum, "Adjudicated draw")
        }
    }

    private fun outcomeToBotResult(outcome: GameOutcome, moveCount: Int): BotMatchOutcome = when (outcome) {
        GameOutcome.WHITE_WINS_CHECKMATE -> BotMatchOutcome(MatchResult.WHITE_WIN, moveCount, "Checkmate")
        GameOutcome.BLACK_WINS_CHECKMATE -> BotMatchOutcome(MatchResult.BLACK_WIN, moveCount, "Checkmate")
        GameOutcome.WHITE_WINS_TIME -> BotMatchOutcome(MatchResult.WHITE_WIN, moveCount, "On time")
        GameOutcome.BLACK_WINS_TIME -> BotMatchOutcome(MatchResult.BLACK_WIN, moveCount, "On time")
        GameOutcome.WHITE_WINS_RESIGNATION -> BotMatchOutcome(MatchResult.WHITE_WIN, moveCount, "Resignation")
        GameOutcome.BLACK_WINS_RESIGNATION -> BotMatchOutcome(MatchResult.BLACK_WIN, moveCount, "Resignation")
        GameOutcome.DRAW_STALEMATE -> BotMatchOutcome(MatchResult.DRAW, moveCount, "Stalemate")
        GameOutcome.DRAW_REPETITION -> BotMatchOutcome(MatchResult.DRAW, moveCount, "Repetition")
        GameOutcome.DRAW_FIFTY_MOVE -> BotMatchOutcome(MatchResult.DRAW, moveCount, "50-move rule")
        GameOutcome.DRAW_INSUFFICIENT_MATERIAL -> BotMatchOutcome(MatchResult.DRAW, moveCount, "Insufficient material")
        else -> BotMatchOutcome(MatchResult.DRAW, moveCount, "Draw")
    }
}
