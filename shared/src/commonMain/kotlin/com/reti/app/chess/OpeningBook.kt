package com.reti.app.chess

import kotlin.random.Random

/**
 * Curated ECO opening trie serving three roles:
 * 1. Opening Name Whisper in minimal UI mode.
 * 2. Rich 1–2 sentence strategic commentary for Move Commentary mode.
 * 3. Natural, varied opening-book replies for the built-in Kotlin engine.
 */
object OpeningBook {

    data class OpeningLine(
        val eco: String,
        val name: String,
        val uciMoves: List<String>,
        val commentary: String,
        val weight: Int = 10,
    )

    data class OpeningMatch(
        val eco: String,
        val name: String,
        val commentary: String,
        val matchedDepth: Int,
    )

    private fun line(
        eco: String,
        name: String,
        moves: String,
        commentary: String,
        weight: Int = 10,
    ): OpeningLine = OpeningLine(
        eco = eco,
        name = name,
        uciMoves = moves.trim().split(' ').filter { it.isNotEmpty() },
        commentary = commentary,
        weight = weight,
    )

    val LINES: List<OpeningLine> = listOf(
        // King's Pawn (1. e4)
        line(
            "B00", "King's Pawn", "e2e4",
            "King's Pawn opening — claims central space immediately and opens lines for both the queen and light-squared bishop. White invites an open, lively piece battle.",
            18,
        ),
        line(
            "C20", "Open Game", "e2e4 e7e5",
            "Black mirrors White in the center, planting a stake on e5 to contest d4 and f4. Both sides prepare rapid development toward classical middlegame tactics.",
            16,
        ),
        line(
            "C40", "King's Knight", "e2e4 e7e5 g1f3",
            "White develops with tempo, attacking the undefended e5 pawn right away. Black now has to decide between classic defense or sharp counterplay.",
            14,
        ),
        line(
            "C44", "King's Knight · Nc6", "e2e4 e7e5 g1f3 b8c6",
            "Black defends e5 naturally while developing a knight toward the center — the gateway to the Italian Game, Ruy Lopez, and Scotch.",
            15,
        ),
        line(
            "C40", "Damiano Defense", "e2e4 e7e5 g1f3 f7f6",
            "The historic Damiano Defense (1512) — looks solid at first glance, yet weakens the kingside diagonal toward Black's king. White can even sacrifice on e5 for a fierce attack.",
            2,
        ),
        line(
            "C41", "Philidor Defense", "e2e4 e7e5 g1f3 d7d6",
            "Philidor Defense — reinforces e5 with a pawn rather than a knight, keeping the structure resilient. Black accepts a slightly cramped bishop in exchange for a tough center.",
            6,
        ),
        line(
            "C42", "Petroff Defense", "e2e4 e7e5 g1f3 g8f6",
            "Petroff Defense — instead of passively defending e5, Black counterattacks White's e4 pawn immediately. A rock-solid, symmetrical choice favored by patient positional players.",
            9,
        ),
        line(
            "C42", "Petroff · Classical", "e2e4 e7e5 g1f3 g8f6 f3e5 d7d6 e5f3 f6e4",
            "Classical Petroff — Black smartly kicks the e5 knight first with d6 before regaining the e4 pawn. The open e-file guarantees clean development for both armies.",
            8,
        ),
        line(
            "C44", "Scotch Game", "e2e4 e7e5 g1f3 b8c6 d2d4",
            "Scotch Game — White strikes the center early to force open lines before Black can consolidate. Trading pawns gives White active central pieces and immediate space.",
            10,
        ),
        line(
            "C45", "Scotch · Classical", "e2e4 e7e5 g1f3 b8c6 d2d4 e5d4 f3d4 f8c5",
            "Classical Scotch — Black develops briskly while aiming right back at the centralized d4 knight. Both sides fight directly for initiative in an open center.",
            9,
        ),
        line(
            "C47", "Four Knights Game", "e2e4 e7e5 g1f3 b8c6 b1c3 g8f6",
            "Four Knights Game — all four knights step into natural central posts before the bishops commit. Calm and balanced on the surface, with quiet plans for a d4 break.",
            8,
        ),
        line(
            "C50", "Italian Game", "e2e4 e7e5 g1f3 b8c6 f1c4",
            "Italian Game — one of chess's oldest openings, aiming the bishop straight at Black's tender f7 square. White prepares quick castling and a steady push for the center.",
            14,
        ),
        line(
            "C50", "Giuoco Piano", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5",
            "Giuoco Piano ('Quiet Game') — Black answers symmetrically, eyeing f2 and fighting for d4. Despite the calm name, sharp central breaks are never far away.",
            12,
        ),
        line(
            "C50", "Giuoco Pianissimo", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 d2d3 g8f6",
            "Giuoco Pianissimo ('Very Quiet Game') — White keeps the center closed for now to maneuver slowly toward kingside pressure. Every minor piece gets placed with surgical care.",
            12,
        ),
        line(
            "C51", "Evans Gambit", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 b2b4",
            "Evans Gambit — a swashbuckling 19th-century pawn sacrifice to deflect Black's bishop and build a massive central steamroller with c3 and d4. Pure romantic initiative.",
            7,
        ),
        line(
            "C53", "Italian · Classical", "e2e4 e7e5 g1f3 b8c6 f1c4 f8c5 c2c3 g8f6 d2d4",
            "Classical Italian strike — White uses the c3 pawn to launch d4 with tempo against the bishop. The center opens up right as both kings look for shelter.",
            10,
        ),
        line(
            "C55", "Two Knights Defense", "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6",
            "Two Knights Defense — Black chooses active counterattack on e4 over symmetry. This invites bold tactical skirmishes around f7 and the central files.",
            11,
        ),
        line(
            "C57", "Two Knights · Polerio", "e2e4 e7e5 g1f3 b8c6 f1c4 g8f6 f3g5 d7d5 e4d5 c6a5",
            "Classic Two Knights counter-gambit — Black sacrifices a pawn to chase White's bishop off the dangerous diagonal and seize a roaring lead in development.",
            8,
        ),
        line(
            "C60", "Ruy Lopez", "e2e4 e7e5 g1f3 b8c6 f1b5",
            "Ruy Lopez (Spanish Game) — pressures the c6 knight that indirectly guards Black's e5 pawn. White plays for deep, lasting central control rather than quick cheap tricks.",
            15,
        ),
        line(
            "C65", "Ruy Lopez · Berlin", "e2e4 e7e5 g1f3 b8c6 f1b5 g8f6",
            "Berlin Defense — Black ignores the b5 bishop to counterattack e4 right away. Famous for steering games into razor-sharp, queenless technical battles.",
            10,
        ),
        line(
            "C70", "Ruy Lopez · Morphy Defense", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 f1a4",
            "Morphy Defense — Black questions the bishop immediately, gaining the option to expand with b5 whenever needed. White keeps the pressure alive along the a4–e8 diagonal.",
            14,
        ),
        line(
            "C78", "Ruy Lopez · Closed", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 f1a4 g8f6 e1g1 f8e7",
            "Closed Ruy Lopez — both sides tuck their kings away and brace for a rich strategic struggle. White eyes c3 and d4 while Black prepares queenside counterplay.",
            12,
        ),
        line(
            "C68", "Ruy Lopez · Exchange", "e2e4 e7e5 g1f3 b8c6 f1b5 a7a6 b5c6 d7c6",
            "Exchange Ruy Lopez — White doubles Black's c-pawns to create a healthier kingside pawn majority for the endgame, while Black gains the active bishop pair as compensation.",
            8,
        ),
        line(
            "C25", "Vienna Game", "e2e4 e7e5 b1c3",
            "Vienna Game — develops the queenside knight first to guard e4 and keep the aggressive f4 pawn break in reserve. Flexible and deceptively venomous.",
            8,
        ),
        line(
            "C26", "Vienna · Falkbeer", "e2e4 e7e5 b1c3 g8f6 f1c4",
            "Vienna with Bc4 — White blends quiet Italian development with a coiled spring on the f-file, keeping both positional control and kingside attacks alive.",
            7,
        ),
        line(
            "C30", "King's Gambit", "e2e4 e7e5 f2f4",
            "King's Gambit — a fearless romantic offer of the f-pawn to lure Black out of the center and open the f-file for White's rook. Safety takes a back seat to attack.",
            6,
        ),
        line(
            "C33", "King's Gambit Accepted", "e2e4 e7e5 f2f4 e5f4 g1f3",
            "King's Gambit Accepted — Black pockets the pawn while White develops Nf3 to stop Qh4+ and prepare a quick central takeover with d4.",
            6,
        ),
        line(
            "C23", "Bishop's Opening", "e2e4 e7e5 f1c4",
            "Bishop's Opening — sidesteps Petroff lines by placing the bishop on the lively a2–g8 diagonal before the f-pawn is blocked by a knight.",
            7,
        ),

        // Sicilian Defense (1. e4 c5)
        line(
            "B20", "Sicilian Defense", "e2e4 c7c5",
            "Sicilian Defense — Black fights for the d4 square asymmetrically from the flank instead of mirroring White. This imbalance sparks chess's sharpest counterattacking battles.",
            16,
        ),
        line(
            "B22", "Sicilian · Alapin", "e2e4 c7c5 c2c3",
            "Alapin Sicilian — White bypasses sprawling Open Sicilian theory, preparing a sturdy pawn duo on d4 and e4 to claim a broad central presence.",
            9,
        ),
        line(
            "B23", "Sicilian · Closed", "e2e4 c7c5 b1c3 b8c6",
            "Closed Sicilian — White avoids an early central clash, steering toward a slow kingside buildup while Black readies queenside expansion with g6 and b5.",
            9,
        ),
        line(
            "B30", "Sicilian · Rossolimo", "e2e4 c7c5 g1f3 b8c6 f1b5",
            "Rossolimo Sicilian — White puts immediate pressure on Black's c6 knight, threatening to fracture Black's queenside pawns before the center even opens.",
            9,
        ),
        line(
            "B32", "Sicilian · Open", "e2e4 c7c5 g1f3 b8c6 d2d4 c5d4 f3d4",
            "Open Sicilian — White trades a flank pawn for central space and free piece activity, while Black gains an extra central pawn and the half-open c-file.",
            12,
        ),
        line(
            "B33", "Sicilian · Sveshnikov", "e2e4 c7c5 g1f3 b8c6 d2d4 c5d4 f3d4 g8f6 b1c3 e7e5",
            "Sveshnikov Sicilian — Black boldy kicks the central knight with e5, accepting a backward d6 pawn in exchange for roaring dynamic piece activity.",
            9,
        ),
        line(
            "B40", "Sicilian · Paulsen", "e2e4 c7c5 g1f3 e7e6 d2d4 c5d4 f3d4",
            "Paulsen Sicilian — Black keeps the center elastic with e6, waiting to strike back with a6, Qc7, and a timely central break once White overextends.",
            10,
        ),
        line(
            "B50", "Sicilian · Classical", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3",
            "Open Sicilian with d6 — both sides claim their battlegrounds: White eyes kingside space while Black's pieces coil behind a compact pawn shield.",
            12,
        ),
        line(
            "B70", "Sicilian · Dragon", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 g7g6",
            "Sicilian Dragon — Black prepares a razor-sharp bishop on g7 breathing fire down the long diagonal toward White's queenside. Opposite-side castling races often follow.",
            10,
        ),
        line(
            "B90", "Sicilian · Najdorf", "e2e4 c7c5 g1f3 d7d6 d2d4 c5d4 f3d4 g8f6 b1c3 a7a6",
            "Sicilian Najdorf — a6 looks modest, yet it seals off b5 from White's knights and bishops while fueling queenside expansion with e5 or b5. Chess's ultimate tactical arena.",
            12,
        ),

        // French, Caro-Kann, Scandinavian, Pirc, Alekhine
        line(
            "C00", "French Defense", "e2e4 e7e6",
            "French Defense — Black prepares a rock-solid d5 counter-thrust into White's center. It trades a quiet light-squared bishop for a sturdy, counterattacking pawn chain.",
            12,
        ),
        line(
            "C02", "French · Advance", "e2e4 e7e6 d2d4 d7d5 e4e5 c7c5",
            "Advance French — White locks the center to claim kingside space, and Black wastes zero time undermining the base of White's pawn chain with c5.",
            10,
        ),
        line(
            "C01", "French · Exchange", "e2e4 e7e6 d2d4 d7d5 e4d5 e6d5",
            "Exchange French — releases central tension immediately, giving both sides an open e-file and free diagonals. Subtle piece activity decides this calm structure.",
            8,
        ),
        line(
            "C10", "French · Classical", "e2e4 e7e6 d2d4 d7d5 b1c3 g8f6",
            "Classical French — Black pressures the e4 pawn directly, forcing White to decide whether to push e5 or bolster the center with Bg5.",
            10,
        ),
        line(
            "C11", "French · Winawer", "e2e4 e7e6 d2d4 d7d5 b1c3 f8b4",
            "Winawer French — Black pins the c3 knight to undermine e4, inviting wild structural imbalances where White's bishop pair duels Black's queenside pressure.",
            9,
        ),
        line(
            "B10", "Caro-Kann Defense", "e2e4 c7c6",
            "Caro-Kann Defense — supports d5 with the c-pawn so Black's light-squared bishop stays free. Calm, durable, and built to outlast reckless attacks.",
            12,
        ),
        line(
            "B12", "Caro-Kann · Advance", "e2e4 c7c6 d2d4 d7d5 e4e5 c8f5",
            "Advance Caro-Kann — Black gets the light-squared bishop outside the pawn chain before closing with e6, leaving a clean, harmonious setup.",
            10,
        ),
        line(
            "B13", "Caro-Kann · Exchange", "e2e4 c7c6 d2d4 d7d5 e4d5 c6d5",
            "Exchange Caro-Kann — creates a clean Carlsbad pawn structure where White can play on the kingside while Black plans a classic queenside minority attack.",
            8,
        ),
        line(
            "B18", "Caro-Kann · Classical", "e2e4 c7c6 d2d4 d7d5 b1c3 d5e4 c3e4 c8f5",
            "Classical Caro-Kann — Black develops the bishop with tempo against White's centralized knight, aiming for a squeaky-clean endgame structure.",
            10,
        ),
        line(
            "B01", "Scandinavian Defense", "e2e4 d7d5 e4d5 d8d5 b1c3",
            "Scandinavian Defense — Black challenges e4 on move one and brings the queen out early; White gains a free developing tempo by chasing her with Nc3.",
            8,
        ),
        line(
            "B06", "Modern Defense", "e2e4 g7g6 d2d4 f8g7",
            "Modern Defense — Black concedes the center temporarily to aim a sniper bishop from g7, planning to strike White's broad pawn front once it commits.",
            7,
        ),
        line(
            "B07", "Pirc Defense", "e2e4 d7d6 d2d4 g8f6 b1c3 g7g6",
            "Pirc Defense — a coiled hypermodern defense inviting White to build an ambitious center that Black hopes to counterattack with e5 or c5.",
            8,
        ),
        line(
            "B02", "Alekhine Defense", "e2e4 g8f6 e4e5 f6d5",
            "Alekhine Defense — Black provokes White's pawns forward to chase the knight, hoping to turn White's advanced center into an overextended target.",
            6,
        ),

        // Queen's Pawn (1. d4)
        line(
            "D00", "Queen's Pawn", "d2d4",
            "Queen's Pawn opening — claims central territory with a pawn already backed by the queen. Tends to produce rich strategic battles with deep structural plans.",
            16,
        ),
        line(
            "D00", "Closed Game", "d2d4 d7d5",
            "Black meets White's d-pawn head-on, anchoring a firm stake in the center to block e4 and prepare either the Queen's Gambit or a solid Slav setup.",
            15,
        ),
        line(
            "D02", "London System", "d2d4 d7d5 c1f4 g8f6 e2e3",
            "London System — White places the dark-squared bishop outside the pawn chain before sealing a resilient pyramid with e3. Calm, cohesive, and notoriously hard to break down.",
            12,
        ),
        line(
            "D02", "London System", "d2d4 g8f6 c1f4 d7d5 e2e3",
            "London System — White completes the signature bishop-and-pawn pyramid, eyeing steady central control around e5 and safe kingside development.",
            12,
        ),
        line(
            "D06", "Queen's Gambit", "d2d4 d7d5 c2c4",
            "Queen's Gambit — offers the c-pawn to deflect Black's central d5 anchor and claim the middle. It's not a true sacrifice, since White usually regains the pawn easily.",
            15,
        ),
        line(
            "D10", "Slav Defense", "d2d4 d7d5 c2c4 c7c6",
            "Slav Defense — buttresses d5 solidly while keeping Black's c8 bishop unobstructed. One of the sturdiest answers to the Queen's Gambit.",
            12,
        ),
        line(
            "D15", "Slav · Classical", "d2d4 d7d5 c2c4 c7c6 g1f3 g8f6 b1c3",
            "Classical Slav — both sides develop cleanly around the central tension, waiting for the right moment to open the d- and c-files.",
            10,
        ),
        line(
            "D20", "Queen's Gambit Accepted", "d2d4 d7d5 c2c4 d5c4",
            "Queen's Gambit Accepted — Black surrenders the center briefly to simplify and prepare an active c5 break rather than clinging awkwardly to the extra pawn.",
            9,
        ),
        line(
            "D30", "Queen's Gambit Declined", "d2d4 d7d5 c2c4 e7e6",
            "Queen's Gambit Declined — Black holds firm on d5, prioritizing king safety and classic central balance before liberating the queenside later.",
            14,
        ),
        line(
            "D35", "QGD · Exchange", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 c4d5 e6d5",
            "Exchange Queen's Gambit — clarifies the pawn structure early, setting up a timeless strategic duel between White's queenside minority attack and Black's kingside play.",
            10,
        ),
        line(
            "D37", "QGD · Classical", "d2d4 d7d5 c2c4 e7e6 b1c3 g8f6 g1f3 f8e7",
            "Classical QGD — harmonious, disciplined development from both sides; Black unpins and prepares to castle before challenging White's center.",
            12,
        ),
        line(
            "D03", "Torre Attack", "d2d4 g8f6 g1f3 e7e6 c1g5",
            "Torre Attack — pins Black's f6 knight to ease pressure on e4 and steer toward a quiet, flexible kingside initiative.",
            7,
        ),
        line(
            "D04", "Colle System", "d2d4 d7d5 g1f3 g8f6 e2e3 e7e6 f1d3",
            "Colle System — modest on the surface, yet White's bishop and knight coil smoothly behind a planned e4 push aimed right at the kingside.",
            7,
        ),

        // Indian Defenses (1. d4 Nf6)
        line(
            "A45", "Indian Defense", "d2d4 g8f6",
            "Indian Defense — Black stops White's immediate e4 push with a piece rather than a pawn, keeping the center fluid and full of counterattacking options.",
            14,
        ),
        line(
            "E00", "Catalan Opening", "d2d4 g8f6 c2c4 e7e6 g2g3 d7d5 f1g2",
            "Catalan Opening — combines Queen's Gambit central space with a venomous fianchetto bishop on g2 that radiates pressure across the entire queenside.",
            11,
        ),
        line(
            "E12", "Queen's Indian Defense", "d2d4 g8f6 c2c4 e7e6 g1f3 b7b6",
            "Queen's Indian Defense — Black prepares a bishop on b7 to lock down the light squares and contest e4 from afar.",
            9,
        ),
        line(
            "E20", "Nimzo-Indian Defense", "d2d4 g8f6 c2c4 e7e6 b1c3 f8b4",
            "Nimzo-Indian Defense — pins the c3 knight immediately to tighten Black's grip on e4. A masterpiece of hypermodern control and flexible piece play.",
            12,
        ),
        line(
            "E60", "King's Indian Defense", "d2d4 g8f6 c2c4 g7g6 b1c3 f8g7 e2e4 d7d6",
            "King's Indian Defense — Black lets White build a grand pawn center so it can strike back viciously later with e5 and a full-scale kingside storm.",
            12,
        ),
        line(
            "D80", "Grünfeld Defense", "d2d4 g8f6 c2c4 g7g6 b1c3 d7d5",
            "Grünfeld Defense — Black immediately attacks White's center, happy to let White erect a big pawn wall only to bombard it with the g7 bishop and c5.",
            10,
        ),
        line(
            "A60", "Benoni Defense", "d2d4 g8f6 c2c4 c7c5 d4d5",
            "Benoni Defense — turns the board into a razor-sharp asymmetrical race: White pushes in the center while Black builds a queenside pawn avalanche.",
            7,
        ),
        line(
            "A80", "Dutch Defense", "d2d4 f7f5",
            "Dutch Defense — an aggressive flank strike contesting e4 from move one and signaling Black's ambition to attack on the kingside.",
            6,
        ),

        // Flank Openings (1. Nf3 — Réti! & 1. c4 — English)
        line(
            "A04", "Réti Opening", "g1f3",
            "Réti Opening — a hypermodern first move controlling d4 and e5 with a piece before committing a single pawn. Keeps every structure open while probing Black's intentions.",
            14,
        ),
        line(
            "A09", "Réti Opening · Classical", "g1f3 d7d5 c2c4",
            "Classical Réti — challenges Black's d5 center from the flank rather than occupying it head-on, embodying Richard Réti's philosophy of distant piece control.",
            12,
        ),
        line(
            "A09", "Réti Opening · Accepted", "g1f3 d7d5 c2c4 d5c4 e2e3",
            "Réti Accepted — Black grabs the c4 pawn while White calmly opens the light-squared bishop to recapture with fluid central development.",
            10,
        ),
        line(
            "A06", "Réti · King's Indian Attack", "g1f3 d7d5 g2g3 g8f6 f1g2",
            "Réti with fianchetto — White settles the bishop on the long diagonal to exert quiet, lasting pressure across the center and queenside.",
            11,
        ),
        line(
            "A05", "Réti · Symmetrical", "g1f3 g8f6 g2g3 g7g6 f1g2 f8g7",
            "Symmetrical Réti — both sides fianchetto harmoniously, turning the opening into a refined contest of timing before the first central pawn break.",
            10,
        ),
        line(
            "A10", "English Opening", "c2c4",
            "English Opening — fights for the d5 square from the flank, often creating a reversed Sicilian with an extra tempo and rich positional flexibility.",
            12,
        ),
        line(
            "A20", "English · Reversed Sicilian", "c2c4 e7e5 b1c3 g8f6",
            "Reversed Sicilian English — White plays a Sicilian structure a full move up, aiming to dominate the d5 square and the long diagonal.",
            10,
        ),
        line(
            "A30", "English · Symmetrical", "c2c4 c7c5 b1c3 b8c6 g2g3",
            "Symmetrical English — a balanced positional duel where small advantages on the d5 square and queenside files decide the middlegame.",
            10,
        ),
        line(
            "A02", "Bird's Opening", "f2f4 d7d5 g1f3",
            "Bird's Opening — an offbeat flank thrust seizing the e5 square early and steering straight into creative, unscripted territory.",
            4,
        ),
    )

    /** Returns the deepest named opening (plus its 2-sentence commentary) matching [playedUciMoves]. */
    fun identify(playedUciMoves: List<String>, initialFen: String = BoardState.INITIAL_FEN): OpeningMatch? {
        if (initialFen != BoardState.INITIAL_FEN || playedUciMoves.isEmpty()) return null
        var best: OpeningLine? = null
        for (entry in LINES) {
            if (entry.uciMoves.size > playedUciMoves.size) continue
            var matches = true
            for (i in entry.uciMoves.indices) {
                if (entry.uciMoves[i] != playedUciMoves[i]) {
                    matches = false
                    break
                }
            }
            if (matches && (best == null || entry.uciMoves.size >= best.uciMoves.size)) {
                best = entry
            }
        }
        return best?.let { OpeningMatch(it.eco, it.name, it.commentary, it.uciMoves.size) }
    }

    /** Picks a weighted book reply UCI move from [playedUciMoves], or null if out of book. */
    fun pickBookMove(
        playedUciMoves: List<String>,
        initialFen: String = BoardState.INITIAL_FEN,
        random: Random = Random.Default,
    ): String? {
        if (initialFen != BoardState.INITIAL_FEN) return null
        val ply = playedUciMoves.size
        val candidates = LinkedHashMap<String, Int>()
        for (entry in LINES) {
            if (entry.uciMoves.size <= ply) continue
            var matches = true
            for (i in 0 until ply) {
                if (entry.uciMoves[i] != playedUciMoves[i]) {
                    matches = false
                    break
                }
            }
            if (matches) {
                val nextUci = entry.uciMoves[ply]
                candidates[nextUci] = (candidates[nextUci] ?: 0) + entry.weight
            }
        }
        if (candidates.isEmpty()) return null
        val total = candidates.values.sum()
        var roll = random.nextInt(total)
        for ((uci, weight) in candidates) {
            roll -= weight
            if (roll < 0) return uci
        }
        return candidates.keys.first()
    }
}
