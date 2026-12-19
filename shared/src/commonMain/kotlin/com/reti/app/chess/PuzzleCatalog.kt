package com.reti.app.chess

/** Difficulty / category grouping for offline tactical puzzles and endgame studies. */
enum class PuzzleTier(val id: String, val label: String) {
    BEGINNER("beginner", "Beginner"),
    INTERMEDIATE("intermediate", "Intermediate"),
    ADVANCED("advanced", "Advanced"),
    STUDY("study", "Studies"),
}

/**
 * Curated offline chess puzzle or endgame study.
 *
 * [solutionUcis] always has odd length: indices 0, 2, 4... are the player's moves,
 * and indices 1, 3... are the opponent's forced/principled replies played automatically.
 */
data class ChessPuzzle(
    val id: String,
    val title: String,
    val tier: PuzzleTier,
    val theme: String,
    val prompt: String,
    val fen: String,
    val solutionUcis: List<String>,
    val expectMate: Boolean,
    val solvedNote: String,
) {
    val playerSide: Side
        get() = if (fen.split(' ').getOrNull(1) == "b") Side.BLACK else Side.WHITE
}

/** 20 hand-verified offline tactical puzzles and classical endgame studies. */
object PuzzleCatalog {

    val ALL: List<ChessPuzzle> = listOf(
        // ---------------------------------------------------------------------
        // BEGINNER (6)
        // ---------------------------------------------------------------------
        ChessPuzzle(
            id = "p01_corridor_mate",
            title = "Corridor mate",
            tier = PuzzleTier.BEGINNER,
            theme = "Mate in 1",
            prompt = "White to move. Black's king is trapped behind its own pawns.",
            fen = "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1",
            solutionUcis = listOf("d1d8"),
            expectMate = true,
            solvedNote = "Back-rank checkmate! Always check whether a castled king has an escape square before leaving the back rank unguarded.",
        ),
        ChessPuzzle(
            id = "p02_queens_kiss",
            title = "Battery finish",
            tier = PuzzleTier.BEGINNER,
            theme = "Mate in 1",
            prompt = "White to move. Combine queen and bishop on the long diagonal.",
            fen = "5rk1/5p1p/8/8/6Q1/8/1B3PPP/6K1 w - - 0 1",
            solutionUcis = listOf("g4g7"),
            expectMate = true,
            solvedNote = "Qxg7# seals the corner cleanly — the distant bishop on b2 protects the queen from capture across the whole board.",
        ),
        ChessPuzzle(
            id = "p03_knights_ambush",
            title = "Knight's ambush",
            tier = PuzzleTier.BEGINNER,
            theme = "Royal fork",
            prompt = "White to move. Find a knight leap that hits two royal targets at once.",
            fen = "2q1k2r/pp3ppp/8/8/4N3/8/PPP2PPP/3R2K1 w k - 0 1",
            solutionUcis = listOf("e4d6", "e8e7", "d6c8"),
            expectMate = false,
            solvedNote = "Nd6+ forks king and queen in one jump, leaving Black unable to save both.",
        ),
        ChessPuzzle(
            id = "p04_arabian_corner",
            title = "Arabian corner",
            tier = PuzzleTier.BEGINNER,
            theme = "Mate in 1",
            prompt = "White to move. Rook and knight weave a classic corner checkmate.",
            fen = "7k/R7/pp3N2/8/8/8/5PPP/6K1 w - - 0 1",
            solutionUcis = listOf("a7h7"),
            expectMate = true,
            solvedNote = "The Arabian mate — one of the oldest patterns in chess, where the knight shields the rook and seals the escape square.",
        ),
        ChessPuzzle(
            id = "p05_deadly_pin",
            title = "Diagonal pin",
            tier = PuzzleTier.BEGINNER,
            theme = "Pin & win",
            prompt = "White to move. Freeze Black's queen directly against her own king.",
            fen = "6k1/pp3qpp/8/8/8/1P6/P3BPPP/6K1 w - - 0 1",
            solutionUcis = listOf("e2c4", "f7c4", "b3c4"),
            expectMate = false,
            solvedNote = "Bc4 pins the queen along the a2–g8 diagonal, supported safely by the b3 pawn.",
        ),
        ChessPuzzle(
            id = "p06_black_back_rank",
            title = "Black's ambush",
            tier = PuzzleTier.BEGINNER,
            theme = "Mate in 1",
            prompt = "Black to move. Punish White's unguarded first rank immediately.",
            fen = "4r1k1/5ppp/8/8/Q7/8/5PPP/6K1 b - - 0 1",
            solutionUcis = listOf("e8e1"),
            expectMate = true,
            solvedNote = "Re1# ends the game on the spot — White's queen is too far away to return and block.",
        ),

        // ---------------------------------------------------------------------
        // INTERMEDIATE (6)
        // ---------------------------------------------------------------------
        ChessPuzzle(
            id = "p07_opera_house",
            title = "Opera House finale",
            tier = PuzzleTier.INTERMEDIATE,
            theme = "Mate in 2",
            prompt = "White to move. Paul Morphy's 1858 Paris masterpiece ends with a bold sacrifice.",
            fen = "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 0 1",
            solutionUcis = listOf("b3b8", "d7b8", "d1d8"),
            expectMate = true,
            solvedNote = "Qb8+! forces the knight away from guarding d8, letting Rd8# deliver Morphy's immortal Opera House checkmate.",
        ),
        ChessPuzzle(
            id = "p08_royal_skewer",
            title = "Royal skewer",
            tier = PuzzleTier.INTERMEDIATE,
            theme = "Skewer",
            prompt = "White to move. Drive the king aside to expose the queen behind it.",
            fen = "7q/pp6/5kp1/8/8/1P6/P4PPP/2B3K1 w - - 0 1",
            solutionUcis = listOf("c1b2", "f6e7", "b2h8"),
            expectMate = false,
            solvedNote = "Bb2+ skewers the king straight through to the cornered queen on h8.",
        ),
        ChessPuzzle(
            id = "p09_twin_diagonal",
            title = "Twin diagonals",
            tier = PuzzleTier.INTERMEDIATE,
            theme = "Double attack",
            prompt = "White to move. Use the open diagonal to attack king and rook together.",
            fen = "r5k1/6pp/8/8/8/8/5PPP/3Q2K1 w - - 0 1",
            solutionUcis = listOf("d1d5", "g8f8", "d5a8"),
            expectMate = false,
            solvedNote = "Qd5+ lands right on the central crossroads, checking on g8 while aiming down the opposite diagonal at a8.",
        ),
        ChessPuzzle(
            id = "p10_discovered_thunder",
            title = "Discovered thunder",
            tier = PuzzleTier.INTERMEDIATE,
            theme = "Discovered check",
            prompt = "White to move. Unmask the rook while your knight strikes the black queen.",
            fen = "4k3/5ppp/8/q1p1N3/8/8/3P1PPP/4R1K1 w - - 0 1",
            solutionUcis = listOf("e5c6", "e8f8", "c6a5"),
            expectMate = false,
            solvedNote = "Nc6+ unleashes a discovered check from the e1 rook while leaping straight at Black's queen.",
        ),
        ChessPuzzle(
            id = "p11_anastasias_mate",
            title = "Anastasia's mate",
            tier = PuzzleTier.INTERMEDIATE,
            theme = "Mate in 2",
            prompt = "White to move. Open the h-file with a fearless queen sacrifice.",
            fen = "r2q3k/4N1pp/8/7Q/8/4R3/5PPP/6K1 w - - 0 1",
            solutionUcis = listOf("h5h7", "h8h7", "e3h3"),
            expectMate = true,
            solvedNote = "Qxh7+! pulls the king onto the open h-file so Rh3# delivers Anastasia's mate while the e7 knight seals every escape.",
        ),
        ChessPuzzle(
            id = "p12_black_corridor_sac",
            title = "Corridor sacrifice",
            tier = PuzzleTier.INTERMEDIATE,
            theme = "Mate in 2",
            prompt = "Black to move. Clear the h-file and let the rook deliver the final blow.",
            fen = "6k1/5pp1/1b2r3/8/5p2/7q/6PP/5R1K b - - 0 1",
            solutionUcis = listOf("h3h2", "h1h2", "e6h6"),
            expectMate = true,
            solvedNote = "Qxh2+! drags the king into the line of fire, where Rh6# completes the net with help from the b6 bishop and f4 pawn.",
        ),

        // ---------------------------------------------------------------------
        // ADVANCED (5)
        // ---------------------------------------------------------------------
        ChessPuzzle(
            id = "p13_knight_underpromo",
            title = "Knight coronation",
            tier = PuzzleTier.ADVANCED,
            theme = "Underpromotion",
            prompt = "White to move. A queen won't finish the job — promote with precision.",
            fen = "8/5Ppp/5pkp/3B4/6K1/8/8/8 w - - 0 1",
            solutionUcis = listOf("f7f8n"),
            expectMate = true,
            solvedNote = "f8=N#! Promoting to a queen wouldn't even give check, whereas the knight's jump delivers immediate checkmate.",
        ),
        ChessPuzzle(
            id = "p14_bodens_crisscross",
            title = "Boden's crisscross",
            tier = PuzzleTier.ADVANCED,
            theme = "Mate in 2",
            prompt = "White to move. Rip open the dark diagonal for a twin-bishop checkmate.",
            fen = "2kr3r/pp1n1ppp/2p5/8/5B2/3B1Q2/PPP2PPP/4R1K1 w - - 0 1",
            solutionUcis = listOf("f3c6", "b7c6", "d3a6"),
            expectMate = true,
            solvedNote = "Qxc6+! bxc6 Ba6# — Samuel Boden's famous crisscross checkmate, sealing the king with two sweeping bishops.",
        ),
        ChessPuzzle(
            id = "p15_legals_mate",
            title = "Légal's trap",
            tier = PuzzleTier.ADVANCED,
            theme = "Mate in 2",
            prompt = "White to move. Black just took your queen — prove the attack was worth it.",
            fen = "r2qkb1r/ppp2ppp/2np4/4N3/2B1P3/2NP4/PPP2PPP/R2bK2R w KQkq - 0 1",
            solutionUcis = listOf("c4f7", "e8e7", "c3d5"),
            expectMate = true,
            solvedNote = "Bxf7+ Ke7 Nd5#! First played in Paris in 1750, Légal's mate shows how minor-piece harmony outruns raw material.",
        ),
        ChessPuzzle(
            id = "p16_philidors_legacy",
            title = "Philidor's legacy",
            tier = PuzzleTier.ADVANCED,
            theme = "Mate in 3",
            prompt = "White to move. Unleash a double check that leads to a smothered finale.",
            fen = "5rk1/5Npp/8/8/8/1Q6/5PPP/6K1 w - - 0 1",
            solutionUcis = listOf("f7h6", "g8h8", "b3g8", "f8g8", "h6f7"),
            expectMate = true,
            solvedNote = "Nh6+! Kh8 Qg8+! Rxg8 Nf7# — Philidor's timeless smothered mate, forcing Black's own rook to seal the king in.",
        ),
        ChessPuzzle(
            id = "p17_black_royal_fork",
            title = "Knight's counterstrike",
            tier = PuzzleTier.ADVANCED,
            theme = "Royal fork",
            prompt = "Black to move. Exploit White's exposed back rank with a sharp knight jump.",
            fen = "6k1/pp3ppp/8/4n3/8/8/PPP4P/4Q1K1 b - - 0 1",
            solutionUcis = listOf("e5f3", "g1f1", "f3e1"),
            expectMate = false,
            solvedNote = "Nf3+ forks king and queen simultaneously, sweeping White's queen off the board on the next turn.",
        ),

        // ---------------------------------------------------------------------
        // ENDGAME STUDIES (3)
        // ---------------------------------------------------------------------
        ChessPuzzle(
            id = "p18_reti_1921",
            title = "Réti's 1921 diagonal",
            tier = PuzzleTier.STUDY,
            theme = "Endgame study",
            prompt = "White to move and draw. Step diagonally to chase h5 and escort c6 at once.",
            fen = BoardState.RETI_1921_STUDY_FEN,
            solutionUcis = listOf("h8g7", "h5h4", "g7f6", "a6b6", "f6e5"),
            expectMate = false,
            solvedNote = "1. Kg7! 2. Kf6! 3. Ke5! Richard Réti's 1921 miracle — on a chessboard, a diagonal walk reaches two distant goals in the same number of steps.",
        ),
        ChessPuzzle(
            id = "p19_pawn_breakthrough",
            title = "Three-pawn breakthrough",
            tier = PuzzleTier.STUDY,
            theme = "Endgame study",
            prompt = "White to move. Sacrifice two pawns so the third marches straight to promotion.",
            fen = "8/ppp4k/8/PPP5/8/8/8/6K1 w - - 0 1",
            solutionUcis = listOf("b5b6", "a7b6", "c5c6", "b7c6", "a5a6"),
            expectMate = false,
            solvedNote = "b6! followed by c6! clears the path so the a-pawn queens before Black's king can ever arrive.",
        ),
        ChessPuzzle(
            id = "p20_saavedra_1895",
            title = "Saavedra's 1895 rook",
            tier = PuzzleTier.STUDY,
            theme = "Endgame study",
            prompt = "White to move and win. Beware the stalemate trap on c4 when promoting.",
            fen = "8/2P5/8/8/3r4/8/2K5/k7 w - - 0 1",
            solutionUcis = listOf("c7c8r", "d4a4", "c2b3"),
            expectMate = false,
            solvedNote = "c8=R!! Promoting to a queen allows Rc4+ Qxc4 stalemate — the rook avoids stalemate, threatens Ra8#, and Kb3 wins the rook.",
        ),
    )

    fun byId(id: String): ChessPuzzle? = ALL.firstOrNull { it.id == id }

    fun nextUnsolved(solvedIds: Set<String>, tier: PuzzleTier? = null, afterId: String? = null): ChessPuzzle {
        val pool = if (tier == null) ALL else ALL.filter { it.tier == tier }
        if (pool.isEmpty()) return ALL.first()
        if (afterId != null) {
            val idx = pool.indexOfFirst { it.id == afterId }
            if (idx >= 0) {
                for (offset in 1..pool.size) {
                    val candidate = pool[(idx + offset) % pool.size]
                    if (candidate.id !in solvedIds) return candidate
                }
                return pool[(idx + 1) % pool.size]
            }
        }
        return pool.firstOrNull { it.id !in solvedIds } ?: pool.first()
    }
}
