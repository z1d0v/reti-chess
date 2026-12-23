#include "puzzles.h"

namespace reti {

std::string puzzleTierId(PuzzleTier t) {
    switch (t) {
    case PuzzleTier::Beginner:     return "beginner";
    case PuzzleTier::Intermediate: return "intermediate";
    case PuzzleTier::Advanced:     return "advanced";
    case PuzzleTier::Study:        return "study";
    }
    return "beginner";
}

std::string puzzleTierLabel(PuzzleTier t) {
    switch (t) {
    case PuzzleTier::Beginner:     return "Beginner";
    case PuzzleTier::Intermediate: return "Intermediate";
    case PuzzleTier::Advanced:     return "Advanced";
    case PuzzleTier::Study:        return "Studies";
    }
    return "Beginner";
}

PuzzleTier puzzleTierFromId(const std::string &id) {
    if (id == "intermediate") return PuzzleTier::Intermediate;
    if (id == "advanced")     return PuzzleTier::Advanced;
    if (id == "study")        return PuzzleTier::Study;
    return PuzzleTier::Beginner;
}

Side ChessPuzzle::playerSide() const {
    auto sp = fen.find(' ');
    if (sp != std::string::npos && sp + 1 < fen.size() && fen[sp + 1] == 'b') {
        return Side::Black;
    }
    return Side::White;
}

namespace PuzzleCatalog {

const std::vector<ChessPuzzle> &all() {
    static const std::vector<ChessPuzzle> kAll = {
        // Beginner (6)
        {"p01_corridor_mate", "Corridor mate", PuzzleTier::Beginner, "Mate in 1",
         "White to move. Black's king is trapped behind its own pawns.",
         "6k1/5ppp/8/8/8/8/5PPP/3R2K1 w - - 0 1", {"d1d8"}, true,
         "Back-rank checkmate! Always check whether a castled king has an escape square before leaving the back rank unguarded."},
        {"p02_queens_kiss", "Battery finish", PuzzleTier::Beginner, "Mate in 1",
         "White to move. Combine queen and bishop on the long diagonal.",
         "5rk1/5p1p/8/8/6Q1/8/1B3PPP/6K1 w - - 0 1", {"g4g7"}, true,
         "Qxg7# seals the corner cleanly — the distant bishop on b2 protects the queen from capture across the whole board."},
        {"p03_knights_ambush", "Knight's ambush", PuzzleTier::Beginner, "Royal fork",
         "White to move. Find a knight leap that hits two royal targets at once.",
         "2q1k2r/pp3ppp/8/8/4N3/8/PPP2PPP/3R2K1 w k - 0 1", {"e4d6", "e8e7", "d6c8"}, false,
         "Nd6+ forks king and queen in one jump, leaving Black unable to save both."},
        {"p04_arabian_corner", "Arabian corner", PuzzleTier::Beginner, "Mate in 1",
         "White to move. Rook and knight weave a classic corner checkmate.",
         "7k/R7/pp3N2/8/8/8/5PPP/6K1 w - - 0 1", {"a7h7"}, true,
         "The Arabian mate — one of the oldest patterns in chess, where the knight shields the rook and seals the escape square."},
        {"p05_deadly_pin", "Diagonal pin", PuzzleTier::Beginner, "Pin & win",
         "White to move. Freeze Black's queen directly against her own king.",
         "6k1/pp3qpp/8/8/8/1P6/P3BPPP/6K1 w - - 0 1", {"e2c4", "f7c4", "b3c4"}, false,
         "Bc4 pins the queen along the a2–g8 diagonal, supported safely by the b3 pawn."},
        {"p06_black_back_rank", "Black's ambush", PuzzleTier::Beginner, "Mate in 1",
         "Black to move. Punish White's unguarded first rank immediately.",
         "4r1k1/5ppp/8/8/Q7/8/5PPP/6K1 b - - 0 1", {"e8e1"}, true,
         "Re1# ends the game on the spot — White's queen is too far away to return and block."},

        // Intermediate (6)
        {"p07_opera_house", "Opera House finale", PuzzleTier::Intermediate, "Mate in 2",
         "White to move. Paul Morphy's 1858 Paris masterpiece ends with a bold sacrifice.",
         "4kb1r/p2n1ppp/4q3/4p1B1/4P3/1Q6/PPP2PPP/2KR4 w k - 0 1", {"b3b8", "d7b8", "d1d8"}, true,
         "Qb8+! forces the knight away from guarding d8, letting Rd8# deliver Morphy's immortal Opera House checkmate."},
        {"p08_royal_skewer", "Royal skewer", PuzzleTier::Intermediate, "Skewer",
         "White to move. Drive the king aside to expose the queen behind it.",
         "7q/pp6/5kp1/8/8/1P6/P4PPP/2B3K1 w - - 0 1", {"c1b2", "f6e7", "b2h8"}, false,
         "Bb2+ skewers the king straight through to the cornered queen on h8."},
        {"p09_twin_diagonal", "Twin diagonals", PuzzleTier::Intermediate, "Double attack",
         "White to move. Use the open diagonal to attack king and rook together.",
         "r5k1/6pp/8/8/8/8/5PPP/3Q2K1 w - - 0 1", {"d1d5", "g8f8", "d5a8"}, false,
         "Qd5+ lands right on the central crossroads, checking on g8 while aiming down the opposite diagonal at a8."},
        {"p10_discovered_thunder", "Discovered thunder", PuzzleTier::Intermediate, "Discovered check",
         "White to move. Unmask the rook while your knight strikes the black queen.",
         "4k3/5ppp/8/q1p1N3/8/8/3P1PPP/4R1K1 w - - 0 1", {"e5c6", "e8f8", "c6a5"}, false,
         "Nc6+ unleashes a discovered check from the e1 rook while leaping straight at Black's queen."},
        {"p11_anastasias_mate", "Anastasia's mate", PuzzleTier::Intermediate, "Mate in 2",
         "White to move. Open the h-file with a fearless queen sacrifice.",
         "r2q3k/4N1pp/8/7Q/8/4R3/5PPP/6K1 w - - 0 1", {"h5h7", "h8h7", "e3h3"}, true,
         "Qxh7+! pulls the king onto the open h-file so Rh3# delivers Anastasia's mate while the e7 knight seals every escape."},
        {"p12_black_corridor_sac", "Corridor sacrifice", PuzzleTier::Intermediate, "Mate in 2",
         "Black to move. Clear the h-file and let the rook deliver the final blow.",
         "6k1/5pp1/1b2r3/8/5p2/7q/6PP/5R1K b - - 0 1", {"h3h2", "h1h2", "e6h6"}, true,
         "Qxh2+! drags the king into the line of fire, where Rh6# completes the net with help from the b6 bishop and f4 pawn."},

        // Advanced (5)
        {"p13_knight_underpromo", "Knight coronation", PuzzleTier::Advanced, "Underpromotion",
         "White to move. A queen won't finish the job — promote with precision.",
         "8/5Ppp/5pkp/3B4/6K1/8/8/8 w - - 0 1", {"f7f8n"}, true,
         "f8=N#! Promoting to a queen wouldn't even give check, whereas the knight's jump delivers immediate checkmate."},
        {"p14_bodens_crisscross", "Boden's crisscross", PuzzleTier::Advanced, "Mate in 2",
         "White to move. Rip open the dark diagonal for a twin-bishop checkmate.",
         "2kr3r/pp1n1ppp/2p5/8/5B2/3B1Q2/PPP2PPP/4R1K1 w - - 0 1", {"f3c6", "b7c6", "d3a6"}, true,
         "Qxc6+! bxc6 Ba6# — Samuel Boden's famous crisscross checkmate, sealing the king with two sweeping bishops."},
        {"p15_legals_mate", "Légal's trap", PuzzleTier::Advanced, "Mate in 2",
         "White to move. Black just took your queen — prove the attack was worth it.",
         "r2qkb1r/ppp2ppp/2np4/4N3/2B1P3/2NP4/PPP2PPP/R2bK2R w KQkq - 0 1", {"c4f7", "e8e7", "c3d5"}, true,
         "Bxf7+ Ke7 Nd5#! First played in Paris in 1750, Légal's mate shows how minor-piece harmony outruns raw material."},
        {"p16_philidors_legacy", "Philidor's legacy", PuzzleTier::Advanced, "Mate in 3",
         "White to move. Unleash a double check that leads to a smothered finale.",
         "5rk1/5Npp/8/8/8/1Q6/5PPP/6K1 w - - 0 1", {"f7h6", "g8h8", "b3g8", "f8g8", "h6f7"}, true,
         "Nh6+! Kh8 Qg8+! Rxg8 Nf7# — Philidor's timeless smothered mate, forcing Black's own rook to seal the king in."},
        {"p17_black_royal_fork", "Knight's counterstrike", PuzzleTier::Advanced, "Royal fork",
         "Black to move. Exploit White's exposed back rank with a sharp knight jump.",
         "6k1/pp3ppp/8/4n3/8/8/PPP4P/4Q1K1 b - - 0 1", {"e5f3", "g1f1", "f3e1"}, false,
         "Nf3+ forks king and queen simultaneously, sweeping White's queen off the board on the next turn."},

        // Studies (3)
        {"p18_reti_1921", "Réti's 1921 diagonal", PuzzleTier::Study, "Endgame study",
         "White to move and draw. Step diagonally to chase h5 and escort c6 at once.",
         BoardState::RETI_1921_STUDY_FEN, {"h8g7", "h5h4", "g7f6", "a6b6", "f6e5"}, false,
         "1. Kg7! 2. Kf6! 3. Ke5! Richard Réti's 1921 miracle — on a chessboard, a diagonal walk reaches two distant goals in the same number of steps."},
        {"p19_pawn_breakthrough", "Three-pawn breakthrough", PuzzleTier::Study, "Endgame study",
         "White to move. Sacrifice two pawns so the third marches straight to promotion.",
         "8/ppp4k/8/PPP5/8/8/8/6K1 w - - 0 1", {"b5b6", "a7b6", "c5c6", "b7c6", "a5a6"}, false,
         "b6! followed by c6! clears the path so the a-pawn queens before Black's king can ever arrive."},
        {"p20_saavedra_1895", "Saavedra's 1895 rook", PuzzleTier::Study, "Endgame study",
         "White to move and win. Beware the stalemate trap on c4 when promoting.",
         "8/2P5/8/8/3r4/8/2K5/k7 w - - 0 1", {"c7c8r", "d4a4", "c2b3"}, false,
         "c8=R!! Promoting to a queen allows Rc4+ Qxc4 stalemate — the rook avoids stalemate, threatens Ra8#, and Kb3 wins the rook."},
    };
    return kAll;
}

std::optional<ChessPuzzle> byId(const std::string &id) {
    for (const auto &p : all()) {
        if (p.id == id) return p;
    }
    return std::nullopt;
}

ChessPuzzle nextUnsolved(const std::set<std::string> &solvedIds,
                         std::optional<PuzzleTier> tier,
                         const std::string &afterId) {
    std::vector<ChessPuzzle> pool;
    for (const auto &p : all()) {
        if (!tier.has_value() || p.tier == *tier) pool.push_back(p);
    }
    if (pool.empty()) return all().front();

    if (!afterId.empty()) {
        int idx = -1;
        for (size_t i = 0; i < pool.size(); ++i) {
            if (pool[i].id == afterId) { idx = static_cast<int>(i); break; }
        }
        if (idx >= 0) {
            for (size_t off = 1; off <= pool.size(); ++off) {
                const auto &cand = pool[(idx + off) % pool.size()];
                if (!solvedIds.count(cand.id)) return cand;
            }
            return pool[(idx + 1) % pool.size()];
        }
    }
    for (const auto &p : pool) {
        if (!solvedIds.count(p.id)) return p;
    }
    return pool.front();
}

} // namespace PuzzleCatalog
} // namespace reti
