#include "commentator.h"
#include "opening_book.h"

#include <algorithm>
#include <cmath>
#include <vector>

namespace reti {

namespace {

constexpr int B_DIRS[4][2] = {{-1,-1},{1,-1},{-1,1},{1,1}};
constexpr int R_DIRS[4][2] = {{-1,0},{1,0},{0,-1},{0,1}};
constexpr int Q_DIRS[8][2] = {{-1,-1},{1,-1},{-1,1},{1,1},{-1,0},{1,0},{0,-1},{0,1}};
constexpr int N_OFFS[8][2] = {{-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}};
constexpr int K_OFFS[8][2] = {{-1,-1},{0,-1},{1,-1},{-1,0},{1,0},{-1,1},{0,1},{1,1}};

const char *pieceWord(PieceType t) {
    switch (t) {
    case PieceType::Pawn:   return "pawn";
    case PieceType::Knight: return "knight";
    case PieceType::Bishop: return "bishop";
    case PieceType::Rook:   return "rook";
    case PieceType::Queen:  return "queen";
    case PieceType::King:   return "king";
    default:                return "piece";
    }
}

const char *sideWord(Side s) { return s == Side::White ? "White" : "Black"; }

std::string pick(int seed, const std::vector<std::string> &options) {
    int idx = std::abs(seed) % static_cast<int>(options.size());
    return options[idx];
}

int quickQuiescence(const NativeChessEngine &eval, const BoardState &st, int alpha, int beta, int ply) {
    int standPat = eval.evaluate(st);
    if (ply >= 6) return standPat;
    if (standPat >= beta) return beta;
    if (standPat > alpha) alpha = standPat;
    for (const auto &m : MoveGen::legalMoves(st, true)) {
        int s = -quickQuiescence(eval, MoveGen::applyMove(st, m), -beta, -alpha, ply + 1);
        if (s >= beta) return beta;
        if (s > alpha) alpha = s;
    }
    return alpha;
}

int quickNegamax(const NativeChessEngine &eval, const BoardState &st, int depth, int alpha, int beta, int ply) {
    if (depth <= 0) return quickQuiescence(eval, st, alpha, beta, ply);
    auto legal = MoveGen::legalMoves(st);
    if (legal.empty()) return MoveGen::isInCheck(st, st.turn) ? (-80000 + ply) : 0;
    std::stable_sort(legal.begin(), legal.end(), [](const ChessMove &a, const ChessMove &b) {
        int sa = (a.promotion == PieceType::Queen) ? 900 : (a.isCapture() ? pieceValue(a.captured) * 100 : 0);
        int sb = (b.promotion == PieceType::Queen) ? 900 : (b.isCapture() ? pieceValue(b.captured) * 100 : 0);
        return sa > sb;
    });
    int best = -90000;
    for (const auto &m : legal) {
        int s = -quickNegamax(eval, MoveGen::applyMove(st, m), depth - 1, -beta, -alpha, ply + 1);
        if (s > best) best = s;
        if (s > alpha) alpha = s;
        if (alpha >= beta) break;
    }
    return best;
}

std::optional<std::string> findBestReplySan(const NativeChessEngine &eval, const BoardState &st) {
    auto legal = MoveGen::legalMoves(st);
    if (legal.empty()) return std::nullopt;
    ChessMove bestM = legal[0];
    int bestS = -95000;
    for (const auto &m : legal) {
        int s = -quickQuiescence(eval, MoveGen::applyMove(st, m), -90000, 90000, 0);
        if (s > bestS) { bestS = s; bestM = m; }
    }
    return MoveGen::toSan(st, bestM, &legal);
}

std::vector<int> squaresAttackedByPiece(const BoardState &st, int sq, Side side, PieceType type) {
    std::vector<int> out;
    int f = fileOf(sq), r = rankOf(sq);
    if (type == PieceType::Pawn) {
        int nr = r + (side == Side::White ? 1 : -1);
        if (nr >= 0 && nr < 8) {
            if (f > 0) out.push_back(sqOf(f - 1, nr));
            if (f < 7) out.push_back(sqOf(f + 1, nr));
        }
    } else if (type == PieceType::Knight) {
        for (const auto &o : N_OFFS) if (sqValid(f + o[0], r + o[1])) out.push_back(sqOf(f + o[0], r + o[1]));
    } else if (type == PieceType::King) {
        for (const auto &o : K_OFFS) if (sqValid(f + o[0], r + o[1])) out.push_back(sqOf(f + o[0], r + o[1]));
    } else {
        auto slide = [&](const int dirs[][2], int cnt) {
            for (int i = 0; i < cnt; ++i) {
                int cf = f + dirs[i][0], cr = r + dirs[i][1];
                while (sqValid(cf, cr)) {
                    int t = sqOf(cf, cr);
                    out.push_back(t);
                    if (st.squares[t] != 0) break;
                    cf += dirs[i][0]; cr += dirs[i][1];
                }
            }
        };
        if (type == PieceType::Bishop || type == PieceType::Queen) slide(B_DIRS, 4);
        if (type == PieceType::Rook   || type == PieceType::Queen) slide(R_DIRS, 4);
    }
    return out;
}

std::vector<int> attackersOfSquare(const BoardState &st, int targetSq, Side bySide) {
    std::vector<int> out;
    for (int sq = 0; sq < 64; ++sq) {
        Piece p = st.pieceAt(sq);
        if (p.isEmpty() || p.side != bySide) continue;
        auto attacked = squaresAttackedByPiece(st, sq, bySide, p.type);
        if (std::find(attacked.begin(), attacked.end(), targetSq) != attacked.end()) out.push_back(sq);
    }
    return out;
}

bool isDefendedBy(const BoardState &st, int sq, Side side) {
    if (st.squares[sq] == 0) return MoveGen::isSquareAttacked(st.squares, sq, side);
    auto copy = st.squares;
    copy[sq] = 0;
    return MoveGen::isSquareAttacked(copy, sq, side);
}

int cheapestAttackerValue(const BoardState &st, int sq, Side bySide) {
    int best = 99;
    for (int aSq : attackersOfSquare(st, sq, bySide)) {
        Piece p = st.pieceAt(aSq);
        int v = (p.type == PieceType::King) ? 10 : pieceValue(p.type);
        if (v < best) best = v;
    }
    return best == 99 ? 0 : best;
}

std::vector<std::pair<int, PieceType>> findForkTargets(const BoardState &st, int sq, Side mover, PieceType pt) {
    Side opp = opposite(mover);
    std::vector<std::pair<int, PieceType>> targets;
    for (int tSq : squaresAttackedByPiece(st, sq, mover, pt)) {
        Piece p = st.pieceAt(tSq);
        if (p.isEmpty() || p.side != opp || p.type == PieceType::Pawn) continue;
        bool val = (p.type == PieceType::King) || (pieceValue(p.type) > pieceValue(pt)) || !isDefendedBy(st, tSq, opp);
        if (val) targets.push_back({tSq, p.type});
    }
    std::sort(targets.begin(), targets.end(), [](const auto &a, const auto &b) {
        int wa = a.second == PieceType::King ? 100 : pieceValue(a.second);
        int wb = b.second == PieceType::King ? 100 : pieceValue(b.second);
        return wa > wb;
    });
    return targets;
}

struct PinOrSkewer {
    bool isSkewer = false;
    int frontSq = SQ_NONE;
    PieceType frontType = PieceType::None;
    int backSq = SQ_NONE;
    PieceType backType = PieceType::None;
    std::string lineLabel;
};

std::optional<PinOrSkewer> findPinOrSkewer(const BoardState &st, int sq, Side mover, PieceType pt) {
    if (pt != PieceType::Bishop && pt != PieceType::Rook && pt != PieceType::Queen) return std::nullopt;
    const int (*dirs)[2] = (pt == PieceType::Bishop) ? B_DIRS : (pt == PieceType::Rook ? R_DIRS : Q_DIRS);
    int dCount = (pt == PieceType::Queen) ? 8 : 4;
    Side opp = opposite(mover);
    int f = fileOf(sq), r = rankOf(sq);

    for (int i = 0; i < dCount; ++i) {
        int cf = f + dirs[i][0], cr = r + dirs[i][1];
        int firstSq = SQ_NONE;
        PieceType firstType = PieceType::None;
        while (sqValid(cf, cr)) {
            int curSq = sqOf(cf, cr);
            Piece p = st.pieceAt(curSq);
            if (!p.isEmpty()) {
                if (firstSq == SQ_NONE) {
                    if (p.side != opp) break;
                    firstSq = curSq;
                    firstType = p.type;
                } else {
                    if (p.side != opp) break;
                    std::string lineLabel = (dirs[i][0] == 0)
                                                ? (std::string(1, static_cast<char>('a' + f)) + "-file")
                                                : (dirs[i][1] == 0 ? ("rank " + std::to_string(r + 1)) : "diagonal");
                    int fw = (firstType == PieceType::King) ? 100 : pieceValue(firstType);
                    int bw = (p.type == PieceType::King) ? 100 : pieceValue(p.type);
                    if (bw > fw && (p.type == PieceType::King || p.type == PieceType::Queen) && firstType != PieceType::Pawn) {
                        return PinOrSkewer{false, firstSq, firstType, curSq, p.type, lineLabel};
                    }
                    if (fw > bw && (firstType == PieceType::King || firstType == PieceType::Queen) && pieceValue(p.type) >= 3) {
                        return PinOrSkewer{true, firstSq, firstType, curSq, p.type, lineLabel};
                    }
                    break;
                }
            }
            cf += dirs[i][0]; cr += dirs[i][1];
        }
    }
    return std::nullopt;
}

int computeGamePhase(const BoardState &st) {
    int phase = 0;
    for (int sq = 0; sq < 64; ++sq) {
        PieceType pt = decodeType(st.squares[sq]);
        if (pt == PieceType::Knight || pt == PieceType::Bishop) phase += 1;
        else if (pt == PieceType::Rook) phase += 2;
        else if (pt == PieceType::Queen) phase += 4;
    }
    return phase;
}

bool isKnightOutpost(const BoardState &st, int sq, Side mover) {
    int f = fileOf(sq), r = rankOf(sq);
    if (mover == Side::White && (r < 3 || r > 5)) return false;
    if (mover == Side::Black && (r < 2 || r > 4)) return false;
    int suppRank = r + (mover == Side::White ? -1 : 1);
    uint8_t ownPawn = encodePiece(mover, PieceType::Pawn);
    bool supported = (f > 0 && st.squares[sqOf(f - 1, suppRank)] == ownPawn) ||
                     (f < 7 && st.squares[sqOf(f + 1, suppRank)] == ownPawn);
    if (!supported) return false;
    uint8_t oppPawn = encodePiece(opposite(mover), PieceType::Pawn);
    int dir = (mover == Side::White) ? 1 : -1;
    for (int df : {-1, 1}) {
        int af = f + df;
        if (af < 0 || af > 7) continue;
        for (int rr = r + dir; rr >= 0 && rr < 8; rr += dir) {
            if (st.squares[sqOf(af, rr)] == oppPawn) return false;
        }
    }
    return true;
}

bool isOpenFile(const BoardState &st, int file) {
    for (int r = 0; r < 8; ++r) {
        if (decodeType(st.squares[sqOf(file, r)]) == PieceType::Pawn) return false;
    }
    return true;
}

bool isSemiOpenFile(const BoardState &st, int file, Side mover) {
    uint8_t ownP = encodePiece(mover, PieceType::Pawn);
    uint8_t oppP = encodePiece(opposite(mover), PieceType::Pawn);
    bool hasOwn = false, hasOpp = false;
    for (int r = 0; r < 8; ++r) {
        uint8_t c = st.squares[sqOf(file, r)];
        if (c == ownP) hasOwn = true;
        if (c == oppP) hasOpp = true;
    }
    return !hasOwn && hasOpp;
}

bool isFianchettoSquare(int sq, Side mover) {
    return mover == Side::White ? (sq == sqOf(6, 1) || sq == sqOf(1, 1))
                                : (sq == sqOf(6, 6) || sq == sqOf(1, 6));
}

bool isPassedPawn(const BoardState &st, int sq, Side mover) {
    int f = fileOf(sq), r = rankOf(sq);
    uint8_t oppP = encodePiece(opposite(mover), PieceType::Pawn);
    int dir = (mover == Side::White) ? 1 : -1;
    for (int df = -1; df <= 1; ++df) {
        int cf = f + df;
        if (cf < 0 || cf > 7) continue;
        for (int cr = r + dir; cr >= 0 && cr < 8; cr += dir) {
            if (st.squares[sqOf(cf, cr)] == oppP) return false;
        }
    }
    return true;
}

bool isCentralPawnBreak(const BoardState &before, const ChessMove &m, Side mover) {
    int f = fileOf(m.to), r = rankOf(m.to);
    if (f < 2 || f > 5) return false;
    int oppRank = r + (mover == Side::White ? 1 : -1);
    if (oppRank < 0 || oppRank > 7) return false;
    uint8_t oppP = encodePiece(opposite(mover), PieceType::Pawn);
    return (f > 0 && before.squares[sqOf(f - 1, oppRank)] == oppP) ||
           (f < 7 && before.squares[sqOf(f + 1, oppRank)] == oppP);
}

bool areRooksConnected(const BoardState &st, Side side) {
    int homeRank = (side == Side::White) ? 0 : 7;
    uint8_t rook = encodePiece(side, PieceType::Rook);
    std::vector<int> files;
    for (int f = 0; f < 8; ++f) {
        if (st.squares[sqOf(f, homeRank)] == rook) files.push_back(f);
    }
    if (files.size() != 2) return false;
    for (int f = files[0] + 1; f < files[1]; ++f) {
        if (st.squares[sqOf(f, homeRank)] != 0) return false;
    }
    return true;
}

int centerDistance(int sq) {
    int f = fileOf(sq), r = rankOf(sq);
    return std::max(3 - f, f - 4) + std::max(3 - r, r - 4);
}

bool isKingBoxedIn(const BoardState &st, int kingSq, Side kingSide) {
    int f = fileOf(kingSq), r = rankOf(kingSq);
    for (const auto &o : K_OFFS) {
        int nf = f + o[0], nr = r + o[1];
        if (!sqValid(nf, nr)) continue;
        Piece p = st.pieceAt(sqOf(nf, nr));
        if (p.isEmpty() || p.side != kingSide) return false;
    }
    return true;
}

std::string terminalCommentary(const BoardState &before, const ChessMove &move, const BoardState &after,
                               Piece movedPiece, GameOutcome outcome, const std::string &san, int seed) {
    std::string winner = (outcome == GameOutcome::WhiteWinsCheckmate) ? "White" : "Black";
    Side loser = opposite(before.turn);
    int loserKing = after.findKing(loser);
    PieceType finalType = (move.promotion != PieceType::None) ? move.promotion : movedPiece.type;
    std::string pn = pieceWord(finalType);
    std::string toSq = sqName(move.to);

    if (outcome == GameOutcome::WhiteWinsCheckmate || outcome == GameOutcome::BlackWinsCheckmate) {
        bool isBackRank = (movedPiece.type == PieceType::Rook || movedPiece.type == PieceType::Queen) &&
                          (rankOf(loserKing) == 0 || rankOf(loserKing) == 7) &&
                          rankOf(move.to) == rankOf(loserKing);
        bool isSmothered = (finalType == PieceType::Knight) && isKingBoxedIn(after, loserKing, loser);
        if (isSmothered) {
            return "Smothered checkmate with " + san + "! The knight delivers the final blow while the king is completely boxed in by its own army.";
        }
        if (isBackRank) {
            return "Back-rank checkmate! " + winner + "'s " + pn + " sweeps into " + toSq + " while the opposing king has no breathing room along the edge.";
        }
        return pick(seed, {
            "Checkmate on " + toSq + "! " + winner + "'s " + pn + " seals every escape square to finish the game cleanly.",
            "That's checkmate (" + san + ") — " + winner + "'s attack reaches the king with no defenders left to intervene.",
        });
    }
    if (outcome == GameOutcome::DrawStalemate)
        return "Stalemate! Although the king isn't in check, there isn't a single legal move left — a dramatic escape to a draw.";
    if (outcome == GameOutcome::DrawRepetition)
        return "Draw by threefold repetition — the exact same position has appeared three times, closing out a hard-fought balance.";
    if (outcome == GameOutcome::DrawFiftyMove)
        return "Draw by the fifty-move rule — fifty full moves without a capture or pawn push leave neither side able to break through.";
    if (outcome == GameOutcome::DrawInsufficientMaterial)
        return "Draw by insufficient material — neither army has enough force left on the board to construct a checkmate.";
    return outcomeSubtitle(outcome);
}

std::optional<std::string> retiStudyCommentary(const ChessMove &move, Piece movedPiece, int ply) {
    if (ply == 1 && movedPiece.type == PieceType::King) {
        if (move.to == parseSq("g7")) {
            return "1. Kg7! The iconic Réti diagonal — stepping diagonally moves White closer to Black's h-pawn and closer to supporting the c6 pawn at the exact same time.";
        }
        return "Watch the geometry in Réti's 1921 study: only a diagonal king walk (1. Kg7!) can chase Black's h-pawn while threatening to escort c6.";
    }
    if (ply >= 2 && ply <= 8 && movedPiece.type == PieceType::King && movedPiece.side == Side::White) {
        if (std::abs(fileOf(move.to) - fileOf(move.from)) == 1 &&
            std::abs(rankOf(move.to) - rankOf(move.from)) == 1) {
            return "Another diagonal step on " + sqName(move.to) + " — keeping both threats alive at once: catch the h-pawn or promote on c8.";
        }
    }
    return std::nullopt;
}

} // namespace

namespace MoveCommentator {

std::optional<std::string> initialComment(const std::string &initialFen, const std::string &studyLabel) {
    if (initialFen == BoardState::RETI_1921_STUDY_FEN || !studyLabel.empty()) {
        return "Réti's 1921 study: White's king looks hopelessly behind both pawns, yet a single diagonal walk threatens to chase h5 and support c6 at once.";
    }
    return std::nullopt;
}

std::string commentOnMove(const BoardState &before,
                          const ChessMove &move,
                          const BoardState &after,
                          const std::string &san,
                          const std::vector<std::string> &playedUciMoves,
                          const std::string &initialFen,
                          GameOutcome outcome,
                          const std::string &studyLabel) {
    Side mover = before.turn;
    Side opp = opposite(mover);
    Piece moved = before.pieceAt(move.from);
    if (moved.isEmpty()) return san + " played.";

    std::string pn = pieceWord(moved.type);
    std::string toSq = sqName(move.to);
    std::string moverName = sideWord(mover);
    std::string oppName = sideWord(opp);
    int seed = static_cast<int>((after.zobristHash >> 16) ^ playedUciMoves.size());

    if (isGameOver(outcome)) {
        return terminalCommentary(before, move, after, moved, outcome, san, seed);
    }

    if (initialFen == BoardState::RETI_1921_STUDY_FEN || !studyLabel.empty()) {
        if (auto sc = retiStudyCommentary(move, moved, static_cast<int>(playedUciMoves.size())); sc.has_value()) {
            return *sc;
        }
    }

    if (auto om = OpeningBook::identify(playedUciMoves, initialFen);
        om.has_value() && om->matchedDepth == static_cast<int>(playedUciMoves.size())) {
        return om->commentary;
    }

    NativeChessEngine eval;
    int evalBefore = quickNegamax(eval, before, 2, -90000, 90000, 0);
    int evalAfter = -quickNegamax(eval, after, 2, -90000, 90000, 0);
    int evalDrop = evalBefore - evalAfter;
    auto bestReply = (evalDrop >= 190) ? findBestReplySan(eval, after) : std::nullopt;

    bool inCheckAfter = MoveGen::isInCheck(after, opp);
    bool inCheckBefore = MoveGen::isInCheck(before, mover);
    bool isEndgame = computeGamePhase(after) <= 8;
    bool isOpening = playedUciMoves.size() <= 14;

    auto checkAttackers = inCheckAfter ? attackersOfSquare(after, after.findKing(opp), mover) : std::vector<int>{};
    bool isDoubleCheck = checkAttackers.size() >= 2;
    bool isDiscovered = inCheckAfter && !checkAttackers.empty() &&
                        std::find(checkAttackers.begin(), checkAttackers.end(), move.to) == checkAttackers.end();

    PieceType landedType = (move.promotion != PieceType::None) ? move.promotion : moved.type;
    auto forks = findForkTargets(after, move.to, mover, landedType);
    auto pin = findPinOrSkewer(after, move.to, mover, landedType);

    bool attackedAfter = MoveGen::isSquareAttacked(after.squares, move.to, opp);
    bool defendedAfter = isDefendedBy(after, move.to, mover);
    int cheapestAtk = cheapestAttackerValue(after, move.to, opp);
    bool isMaterialOffer = attackedAfter && (!defendedAfter || (cheapestAtk > 0 && cheapestAtk < pieceValue(landedType)));
    bool isBoldSac = isMaterialOffer && landedType != PieceType::Pawn &&
                     (move.captured == PieceType::None || pieceValue(move.captured) < pieceValue(landedType)) &&
                     evalDrop < 95 && evalAfter >= -120;

    if (move.promotion != PieceType::None) {
        std::string pw = pieceWord(move.promotion);
        if (move.promotion == PieceType::Knight) {
            return "A rare underpromotion to a knight on " + toSq + "! " + moverName +
                   " chooses the knight's unique jump over a queen for immediate tactical precision.";
        }
        return pick(seed, {
            "Coronation on " + toSq + " — the pawn completes its march and returns as a " + pw + ". " + oppName + " now faces overwhelming pressure.",
            moverName + " promotes on " + toSq + " into a new " + pw + ", transforming the balance of the board in a single stroke.",
        });
    }

    if (isDoubleCheck) {
        return "Double check on " + toSq + "! Two pieces strike the " + oppName + " king at once, so no block or capture can help — the king is forced to flee.";
    }
    if (isDiscovered) {
        int rSq = checkAttackers.front();
        std::string rName = pieceWord(after.pieceAt(rSq).type);
        return "Discovered check! Stepping the " + pn + " to " + toSq + " unmasks the " + rName +
               " on " + sqName(rSq) + ", letting " + moverName + " attack two places at once.";
    }

    if (evalDrop >= 210 && evalBefore > -500) {
        std::string hint = bestReply.has_value() ? (" — " + oppName + " can punish it right away with " + *bestReply + ".") : ".";
        if (attackedAfter && !defendedAfter && landedType != PieceType::Pawn) {
            return "A costly slip on " + toSq + " that leaves the " + pn + " undefended" + hint + " Even a moment's distraction gives away real material here.";
        }
        if (bestReply.has_value()) {
            return "Risky choice with " + san + " — it drops crucial control and hands " + oppName + " a sharp tactical shot in " + *bestReply + ". Watch how quickly the evaluation swings.";
        }
        return "A loose move with " + san + " that gives " + oppName + " a real opening. Keeping pieces coordinated matters more than rushing forward here.";
    }

    if (isBoldSac) {
        return pick(seed, {
            "Bold sacrifice on " + toSq + "! " + moverName + " puts the " + pn + " straight into fire to rip open lines and grab a dangerous initiative.",
            "An ambitious offer with " + san + " — " + moverName + " invites the capture to deflect " + oppName + "'s defenders and unlock a sharp tactical sequence.",
        });
    }

    if (forks.size() >= 2) {
        auto [sq1, t1] = forks[0];
        auto [sq2, t2] = forks[1];
        if (t1 == PieceType::King && t2 == PieceType::Queen) {
            return "Royal fork on " + toSq + "! The " + std::string(pieceWord(landedType)) + " attacks the king and queen simultaneously, guaranteeing a crushing win of material.";
        }
        return "Sharp fork from " + toSq + " — the " + std::string(pieceWord(landedType)) + " strikes both the " +
               pieceWord(t1) + " on " + sqName(sq1) + " and the " + pieceWord(t2) + " on " + sqName(sq2) + " at once. " + oppName + " can't save both.";
    }

    if (pin.has_value()) {
        if (pin->isSkewer) {
            return "A piercing skewer along the " + pin->lineLabel + "! Once the " + pieceWord(pin->frontType) +
                   " steps away from " + sqName(pin->frontSq) + ", the " + pieceWord(pin->backType) + " behind it on " + sqName(pin->backSq) + " is exposed.";
        }
        if (pin->backType == PieceType::King) {
            return "The " + pn + " lands on " + toSq + ", pinning the " + pieceWord(pin->frontType) + " on " +
                   sqName(pin->frontSq) + " directly against the king. That piece is legally frozen along the " + pin->lineLabel + ".";
        }
        return "Tactical pin along the " + pin->lineLabel + " — the " + pn + " ties down the " + pieceWord(pin->frontType) +
               " on " + sqName(pin->frontSq) + ", since moving it would uncover the " + pieceWord(pin->backType) + " behind it.";
    }

    if (move.isCastle()) {
        int oppKF = fileOf(after.findKing(opp));
        bool oppWings = (move.isCastleKingSide && oppKF <= 3) || (move.isCastleQueenSide && oppKF >= 5);
        if (oppWings) {
            return moverName + " castles on the opposite wing from " + oppName + "'s king. Expect an aggressive pawn-storm race where every single tempo counts.";
        }
        if (move.isCastleQueenSide) {
            return moverName + " castles queenside — tucking the king away while swinging the rook straight onto the central d-file. A bold, fighting posture.";
        }
        return pick(seed, {
            moverName + " castles kingside, sheltering the king behind its pawn wall and bringing the rook toward the heart of the board.",
            "A calm, timely castle — " + moverName + " secures the king and connects the rooks for the upcoming middlegame fight.",
        });
    }

    if (move.isEnPassant) {
        return "En passant on " + toSq + " — " + moverName + " snatches the pawn in mid-stride as it tried to bypass the fifth rank, cracking open the file.";
    }

    if (inCheckAfter) {
        return pick(seed, {
            moverName + " throws in a check with " + san + ", forcing " + oppName + " to react immediately before carrying out any counter-plan.",
            "Check from " + toSq + "! The " + pn + " disrupts " + oppName + "'s rhythm and forces the defense onto the back foot.",
        });
    }

    if (inCheckBefore) {
        if (move.isCapture() && move.captured != PieceType::None) {
            return moverName + " resolves the check decisively by capturing the attacking " + pieceWord(move.captured) + " on " + toSq + ".";
        }
        if (moved.type == PieceType::King) {
            return "The king steps cleanly out of check to " + toSq + ", keeping the position intact under pressure.";
        }
        return moverName + " interposes the " + pn + " on " + toSq + " to shield the king and blunt the attack.";
    }

    if (move.isCapture() && move.captured != PieceType::None) {
        PieceType ct = move.captured;
        std::string capName = pieceWord(ct);
        bool wasUndef = !MoveGen::isSquareAttacked(before.squares, move.to, opp);
        if (ct == PieceType::Queen && moved.type == PieceType::Queen)
            return "Queens come off the board on " + toSq + ". Removing the heaviest pieces dampens wild tactics and steers the struggle toward an endgame.";
        if (ct == PieceType::Rook && (moved.type == PieceType::Bishop || moved.type == PieceType::Knight) && attackedAfter)
            return moverName + " wins the exchange on " + toSq + ", trading a minor piece for a rook that will carry real weight once files open.";
        if (wasUndef && ct != PieceType::Pawn)
            return "Clean pickup on " + toSq + " — the " + pn + " scoops up " + oppName + "'s undefended " + capName + ", swinging the material balance sharply.";
        if (wasUndef && ct == PieceType::Pawn)
            return moverName + " picks off a loose pawn on " + toSq + ". Small material edges like this quietly decide long endgames.";
        if (pieceValue(ct) > pieceValue(moved.type))
            return "Strong capture on " + toSq + " — the " + pn + " takes down a heavier " + capName + ", leaving " + moverName + " clearly ahead in material.";
        return pick(seed, {
            moverName + " recaptures on " + toSq + " with the " + pn + ", keeping material level while claiming fresh lines for the pieces.",
            "Trading pieces on " + toSq + " clarifies the central tension and opens avenues for the remaining forces.",
        });
    }

    if (moved.type == PieceType::Knight && isKnightOutpost(after, move.to, mover)) {
        return "Plants a commanding knight outpost on " + toSq + " — anchored by a friendly pawn and safe from enemy pawn pushes, it radiates pressure deep into " + oppName + "'s camp.";
    }
    if (moved.type == PieceType::Rook) {
        int tr = rankOf(move.to);
        if ((mover == Side::White && tr == 6) || (mover == Side::Black && tr == 1))
            return "The rook invades the seventh rank on " + toSq + " — a classic strategic stronghold that targets pawns from behind and pins the opposing king down.";
        char fc = static_cast<char>('a' + fileOf(move.to));
        if (isOpenFile(after, fileOf(move.to)))
            return std::string("Swings the rook onto the open ") + fc + "-file — claiming an unobstructed highway straight into " + oppName + "'s territory.";
        if (isSemiOpenFile(after, fileOf(move.to), mover))
            return std::string("Aligns the rook on the half-open ") + fc + "-file, building steady pressure against " + oppName + "'s pawns along the column.";
    }
    if (moved.type == PieceType::Bishop && isFianchettoSquare(move.to, mover) && isOpening) {
        return "Completes the fianchetto on " + toSq + " — sheltering the bishop behind the pawns while aiming down the entire long diagonal.";
    }
    if (moved.type == PieceType::Pawn) {
        if (isPassedPawn(after, move.to, mover) &&
            ((mover == Side::White && rankOf(move.to) >= 4) || (mover == Side::Black && rankOf(move.to) <= 3)))
            return "Pushes a passed pawn forward to " + toSq + " with no enemy pawns left to stop it. Every step forward ties down " + oppName + "'s pieces.";
        if (isCentralPawnBreak(before, move, mover))
            return "Strikes at the center with " + san + " — a purposeful pawn break to challenge " + oppName + "'s structure and open diagonals for the pieces behind it.";
    }

    bool wasThreatened = MoveGen::isSquareAttacked(before.squares, move.from, opp) &&
                         (!isDefendedBy(before, move.from, mover) ||
                          (cheapestAttackerValue(before, move.from, opp) > 0 &&
                           cheapestAttackerValue(before, move.from, opp) < pieceValue(moved.type)));
    if (wasThreatened && !attackedAfter && moved.type != PieceType::Pawn) {
        return "Calmly sidesteps the threat — the " + pn + " retreats to safety on " + toSq + " while staying active in the fight.";
    }
    if (moved.type == PieceType::King && isEndgame && centerDistance(move.to) < centerDistance(move.from)) {
        return "Brings the king toward the center on " + toSq + " — in the endgame, the king sheds its shelter and becomes an active fighting piece.";
    }
    int homeRank = (mover == Side::White) ? 0 : 7;
    if (isOpening && (moved.type == PieceType::Knight || moved.type == PieceType::Bishop) && rankOf(move.from) == homeRank) {
        return pick(seed, {
            "Active development — the " + pn + " enters the game on " + toSq + ", fighting for central squares and bringing " + moverName + " closer to castling.",
            moverName + " brings the " + pn + " out to " + toSq + " to strengthen central control and coordinate the army.",
        });
    }
    if (moved.type == PieceType::Queen && rankOf(move.from) == homeRank && areRooksConnected(after, mover)) {
        return "Lifts the queen to " + toSq + ", clearing the back rank so " + moverName + "'s rooks are now connected and ready to swing into the center.";
    }

    std::string tail = (evalAfter >= 240)
                           ? (moverName + " keeps a firm grip on the initiative.")
                           : (evalAfter <= -240 ? (moverName + " looks to tighten up the defense and stay resourceful.")
                                                : "The balance remains razor-thin with plenty of play ahead.");
    return pick(seed, {
        "A quiet regrouping move — the " + pn + " shifts to " + toSq + " to cover fresh squares before committing. " + tail,
        "Patient maneuvering with " + san + ", improving the " + pn + "'s coordination on " + toSq + ". " + tail,
        "Prophylactic touch on " + toSq + " — " + moverName + " shores up key squares and keeps the position flexible. " + tail,
    });
}

std::string explainHint(const BoardState &before,
                        const ChessMove &move,
                        const std::string &san,
                        const std::vector<std::string> &playedUciMoves,
                        const std::string &initialFen) {
    Side mover = before.turn;
    Side opp = opposite(mover);
    Piece moved = before.pieceAt(move.from);
    if (moved.isEmpty()) return "Consider " + san + " to improve your position.";
    BoardState after = MoveGen::applyMove(before, move);
    GameOutcome out = GameRules::evaluateOutcome(after);
    std::string pn = pieceWord(moved.type);
    PieceType landedType = (move.promotion != PieceType::None) ? move.promotion : moved.type;
    std::string toSq = sqName(move.to);
    std::string oppName = sideWord(opp);

    if (isCheckmate(out))
        return "Play " + san + " for checkmate — it seals off every escape square and finishes the attack on the spot.";

    auto nextUcis = playedUciMoves;
    nextUcis.push_back(move.uci());
    if (auto bm = OpeningBook::identify(nextUcis, initialFen);
        bm.has_value() && bm->matchedDepth == static_cast<int>(nextUcis.size())) {
        return "Consider " + san + " (" + bm->name + "). " + bm->commentary;
    }
    if (move.promotion != PieceType::None)
        return "Push " + san + " to promote into a " + pieceWord(move.promotion) + " on " + toSq + ", seizing a decisive material advantage.";

    bool inCheckBefore = MoveGen::isInCheck(before, mover);
    bool inCheckAfter = MoveGen::isInCheck(after, opp);
    auto checkAttackers = inCheckAfter ? attackersOfSquare(after, after.findKing(opp), mover) : std::vector<int>{};
    if (checkAttackers.size() >= 2)
        return "Look at " + san + " — a double check that forces " + oppName + "'s king to move immediately without any chance to block.";
    if (inCheckAfter && !checkAttackers.empty() &&
        std::find(checkAttackers.begin(), checkAttackers.end(), move.to) == checkAttackers.end()) {
        int rSq = checkAttackers.front();
        return "Look at " + san + " — stepping the " + pn + " aside uncovers a discovered check from your " +
               pieceWord(after.pieceAt(rSq).type) + " on " + sqName(rSq) + ".";
    }

    auto forks = findForkTargets(after, move.to, mover, landedType);
    if (forks.size() >= 2) {
        auto [sq1, t1] = forks[0];
        auto [sq2, t2] = forks[1];
        if (t1 == PieceType::King && t2 == PieceType::Queen)
            return "Consider " + san + " — a royal fork hitting " + oppName + "'s king and queen at the same time to win the queen cleanly.";
        return "Consider " + san + " — it forks the " + pieceWord(t1) + " on " + sqName(sq1) +
               " and the " + pieceWord(t2) + " on " + sqName(sq2) + ", so " + oppName + " cannot save both.";
    }

    if (auto pin = findPinOrSkewer(after, move.to, mover, landedType); pin.has_value()) {
        if (pin->isSkewer)
            return "Look at " + san + " — it skewers the " + pieceWord(pin->frontType) + " on " + sqName(pin->frontSq) +
                   " along the " + pin->lineLabel + ", winning the " + pieceWord(pin->backType) + " behind it.";
        return "Consider " + san + " — it pins the " + pieceWord(pin->frontType) + " on " + sqName(pin->frontSq) +
               " against the " + pieceWord(pin->backType) + " along the " + pin->lineLabel + ", restricting " + oppName + "'s defense.";
    }

    if (move.isCastle()) {
        return move.isCastleQueenSide
                   ? "Consider O-O-O — it tucks your king away while immediately bringing a rook onto the central d-file."
                   : "Consider O-O — castling shelters your king behind its pawn wall and connects your rooks for the middlegame.";
    }
    if (inCheckBefore) {
        if (move.isCapture() && move.captured != PieceType::None)
            return "Play " + san + " to eliminate the checking " + pieceWord(move.captured) + " and restore calm around your king.";
        if (moved.type == PieceType::King)
            return "Step to " + toSq + " (" + san + ") to clear the check while keeping your king on the safest available square.";
        return "Interpose with " + san + " to block the check and keep your pieces coordinated.";
    }
    if (move.isCapture() && move.captured != PieceType::None) {
        bool wasUndef = !MoveGen::isSquareAttacked(before.squares, move.to, opp);
        std::string capName = pieceWord(move.captured);
        if (wasUndef && move.captured != PieceType::Pawn)
            return "Consider " + san + " — " + oppName + "'s " + capName + " on " + toSq + " is undefended, giving you free material right away.";
        if (wasUndef)
            return "Consider " + san + " — it picks up an unguarded pawn on " + toSq + " and weakens " + oppName + "'s structure.";
        if (pieceValue(move.captured) > pieceValue(moved.type))
            return "Look at " + san + " — trading your " + pn + " for a heavier " + capName + " puts you cleanly ahead in material.";
        if (move.captured == PieceType::Queen && moved.type == PieceType::Queen)
            return "Consider " + san + " — trading queens simplifies the board and locks in your positional edge.";
        return "Consider " + san + " — capturing on " + toSq + " resolves central tension and opens active lines for your pieces.";
    }

    bool atkBefore = MoveGen::isSquareAttacked(before.squares, move.from, opp) &&
                     (!isDefendedBy(before, move.from, mover) ||
                      (cheapestAttackerValue(before, move.from, opp) > 0 &&
                       cheapestAttackerValue(before, move.from, opp) < pieceValue(moved.type)));
    if (atkBefore && !MoveGen::isSquareAttacked(after.squares, move.to, opp) && moved.type != PieceType::Pawn) {
        return "Consider " + san + " — your " + pn + " is under fire on " + sqName(move.from) + ", and " + toSq + " keeps it safe while staying active.";
    }
    if (moved.type == PieceType::Knight && isKnightOutpost(after, move.to, mover))
        return "Consider " + san + " — it anchors a powerful knight outpost on " + toSq + " where enemy pawns can't chase it away.";
    if (moved.type == PieceType::Rook) {
        int tr = rankOf(move.to);
        if ((mover == Side::White && tr == 6) || (mover == Side::Black && tr == 1))
            return "Consider " + san + " — invading the seventh rank targets " + oppName + "'s pawns from behind and cramps the enemy king.";
        char fc = static_cast<char>('a' + fileOf(move.to));
        if (isOpenFile(after, fileOf(move.to)))
            return "Consider " + san + " — seizing the open " + std::string(1, fc) + "-file gives your rook an unobstructed highway into " + oppName + "'s camp.";
        if (isSemiOpenFile(after, fileOf(move.to), mover))
            return "Consider " + san + " — lining up on the half-open " + std::string(1, fc) + "-file builds steady pressure against " + oppName + "'s pawns.";
    }
    if (moved.type == PieceType::Bishop && isFianchettoSquare(move.to, mover) && playedUciMoves.size() <= 16)
        return "Consider " + san + " — fianchettoing the bishop shelters it while aiming across the entire long diagonal.";
    if (moved.type == PieceType::Pawn) {
        if (isPassedPawn(after, move.to, mover) &&
            ((mover == Side::White && rankOf(move.to) >= 4) || (mover == Side::Black && rankOf(move.to) <= 3)))
            return "Consider " + san + " — advancing your passed pawn forces " + oppName + "'s pieces onto passive defense.";
        if (isCentralPawnBreak(before, move, mover))
            return "Consider " + san + " — this central pawn break challenges " + oppName + "'s structure and opens lines for your pieces.";
    }
    if (inCheckAfter)
        return "Consider " + san + " — throwing in a check seizes the initiative and forces " + oppName + " onto the defensive.";

    for (int tSq : squaresAttackedByPiece(after, move.to, mover, landedType)) {
        Piece p = after.pieceAt(tSq);
        if (!p.isEmpty() && p.side == opp && p.type != PieceType::Pawn &&
            (pieceValue(p.type) > pieceValue(landedType) || !isDefendedBy(after, tSq, opp))) {
            return "Consider " + san + " — moving the " + pn + " to " + toSq + " creates an immediate threat against " +
                   oppName + "'s " + pieceWord(p.type) + " on " + sqName(tSq) + ".";
        }
    }

    if (moved.type == PieceType::King && computeGamePhase(after) <= 8 && centerDistance(move.to) < centerDistance(move.from))
        return "Consider " + san + " — in the endgame, marching your king toward the center turns it into a decisive fighting piece.";
    int homeRank = (mover == Side::White) ? 0 : 7;
    if (playedUciMoves.size() <= 16 && (moved.type == PieceType::Knight || moved.type == PieceType::Bishop) && rankOf(move.from) == homeRank)
        return "Consider " + san + " — developing your " + pn + " to " + toSq + " claims central squares and prepares castling.";
    if (moved.type == PieceType::Queen && rankOf(move.from) == homeRank && areRooksConnected(after, mover))
        return "Consider " + san + " — lifting the queen clears your back rank and connects both rooks for central play.";

    return "Consider " + san + " — shifting your " + pn + " to " + toSq + " improves piece harmony and tightens your grip on key squares.";
}

} // namespace MoveCommentator
} // namespace reti
