#include "chess.h"
#include "opening_book.h"

#include <algorithm>
#include <chrono>
#include <cmath>
#include <random>
#include <sstream>

namespace reti {

namespace {

// Deterministic SplitMix64 Zobrist keys (matches Kotlin side cleanly).
struct ZobristKeys {
    uint64_t piece[13][64]{};
    uint64_t castling[16]{};
    uint64_t epFile[8]{};
    uint64_t sideToMove = 0;

    ZobristKeys() {
        uint64_t s = 0x9E3779B97F4A7C15ULL;
        auto next = [&]() -> uint64_t {
            s += 0x9E3779B97F4A7C15ULL;
            uint64_t z = s;
            z = (z ^ (z >> 30)) * 0xBF58476D1CE4E5B9ULL;
            z = (z ^ (z >> 27)) * 0x94D049BB133111EBULL;
            return z ^ (z >> 31);
        };
        for (int p = 1; p <= 12; ++p)
            for (int sq = 0; sq < 64; ++sq)
                piece[p][sq] = next();
        for (int i = 0; i < 16; ++i) castling[i] = next();
        for (int i = 0; i < 8; ++i) epFile[i] = next();
        sideToMove = next();
    }
};

const ZobristKeys &zobrist() {
    static const ZobristKeys k;
    return k;
}

constexpr int KNIGHT_D[8][2] = {{-2,-1},{-2,1},{-1,-2},{-1,2},{1,-2},{1,2},{2,-1},{2,1}};
constexpr int KING_D[8][2]   = {{-1,-1},{0,-1},{1,-1},{-1,0},{1,0},{-1,1},{0,1},{1,1}};
constexpr int BISHOP_D[4][2] = {{-1,-1},{1,-1},{-1,1},{1,1}};
constexpr int ROOK_D[4][2]   = {{-1,0},{1,0},{0,-1},{0,1}};

// Tapered PeSTO material & piece-square tables (index 0 = a8 .. 63 = h1).
constexpr int MG_VAL[7] = {0, 82, 337, 365, 477, 1025, 0};
constexpr int EG_VAL[7] = {0, 94, 281, 297, 512, 936, 0};
constexpr int PHASE_W[7] = {0, 0, 1, 1, 2, 4, 0};

constexpr int MG_PAWN[64] = {
      0,   0,   0,   0,   0,   0,   0,   0,
     98, 134,  61,  95,  68, 126,  34, -11,
     -6,   7,  26,  31,  65,  56,  25, -20,
    -14,  13,   6,  21,  23,  12,  17, -23,
    -27,  -2,  -5,  12,  17,   6,  10, -25,
    -26,  -4,  -4, -10,   3,   3,  33, -12,
    -35,  -1, -20, -23, -15,  24,  38, -22,
      0,   0,   0,   0,   0,   0,   0,   0,
};
constexpr int EG_PAWN[64] = {
      0,   0,   0,   0,   0,   0,   0,   0,
    178, 173, 158, 134, 147, 132, 165, 187,
     94, 100,  85,  67,  56,  53,  82,  84,
     32,  24,  13,   5,  -2,   4,  17,  17,
     13,   9,  -3,  -7,  -7,  -8,   3,  -1,
      4,   7,  -6,   1,   0,  -5,  -1,  -8,
     13,   8,   8,  10,  13,   0,   2,  -7,
      0,   0,   0,   0,   0,   0,   0,   0,
};
constexpr int MG_KNIGHT[64] = {
    -167, -89, -34, -49,  61, -97, -15, -107,
     -73, -41,  72,  36,  23,  62,   7,  -17,
     -47,  60,  37,  65,  84, 129,  73,   44,
      -9,  17,  19,  53,  37,  69,  18,   22,
     -13,   4,  16,  13,  28,  19,  21,   -8,
     -23,  -9,  12,  10,  19,  17,  25,  -16,
     -29, -53, -12,  -3,  -1,  18, -14,  -19,
    -105, -21, -58, -33, -17, -28, -19,  -23,
};
constexpr int EG_KNIGHT[64] = {
    -58, -38, -13, -28, -31, -27, -63, -99,
    -25,  -8, -25,  -2,  -9, -25, -24, -52,
    -24, -20,  10,   9,  -1,  -9, -19, -41,
    -17,   3,  22,  22,  22,  11,   8, -18,
    -18,  -6,  16,  25,  16,  17,   4, -18,
    -23,  -3,  -1,  15,  10,  -3, -20, -22,
    -42, -20, -10,  -5,  -2, -20, -23, -44,
    -29, -51, -23, -15, -22, -18, -50, -64,
};
constexpr int MG_BISHOP[64] = {
    -29,   4, -82, -37, -25, -42,   7,  -8,
    -26,  16, -18, -13,  30,  59,  18, -47,
    -16,  37,  43,  40,  35,  50,  37,  -2,
     -4,   5,  19,  50,  37,  37,   7,  -2,
     -6,  13,  13,  26,  34,  12,  10,   4,
      0,  15,  15,  15,  14,  27,  18,  10,
      4,  15,  16,   0,   7,  21,  33,   1,
    -33,  -3, -14, -21, -13, -12, -39, -21,
};
constexpr int EG_BISHOP[64] = {
    -14, -21, -11,  -8,  -7,  -9, -17, -24,
     -8,  -4,   7, -12,  -3, -13,  -4, -14,
      2,  -8,   0,  -1,  -2,   6,   0,   4,
     -3,   9,  12,   9,  14,  10,   3,   2,
     -6,   3,  13,  19,   7,  10,  -3,  -9,
    -12,  -3,   8,  10,  13,   3,  -7, -15,
    -14, -18,  -7,  -1,   4,  -9, -15, -27,
    -23,  -9, -23,  -5,  -9, -16,  -5, -17,
};
constexpr int MG_ROOK[64] = {
     32,  42,  32,  51,  63,   9,  31,  43,
     27,  32,  58,  62,  80,  67,  26,  44,
     -5,  19,  26,  36,  17,  45,  61,  16,
    -24, -11,   7,  26,  24,  35,  -8, -20,
    -36, -26, -12,  -1,   9,  -7,   6, -23,
    -45, -25, -16, -17,   3,   0,  -5, -33,
    -44, -16, -20,  -9,  -1,  11,  -6, -71,
    -19, -13,   1,  17,  16,   7, -37, -26,
};
constexpr int EG_ROOK[64] = {
    13, 10, 18, 15, 12,  12,   8,   5,
    11, 13, 13, 11, -3,   3,   8,   3,
     7,  7,  7,  5,  4,  -3,  -5,  -3,
     4,  3, 13,  1,  2,   1,  -1,   2,
     3,  5,  8,  4, -5,  -6,  -8, -11,
    -4,  0, -5, -1, -7, -12,  -8, -16,
    -6, -6,  0,  2, -9,  -9, -11,  -3,
    -9,  2,  3, -1, -5, -13,   4, -20,
};
constexpr int MG_QUEEN[64] = {
    -28,   0,  29,  12,  59,  44,  43,  45,
    -24, -39,  -5,   1, -16,  57,  28,  54,
    -13, -17,   7,   8,  29,  56,  47,  57,
    -27, -27, -16, -16,  -1,  17,  -2,   1,
     -9, -26,  -9, -10,  -2,  -4,   3,  -3,
    -14,   2, -11,  -2,  -5,   2,  14,   5,
    -35,  -8,  11,   2,   8,  15,  -3,   1,
     -1, -18,  -9,  10, -15, -25, -31, -50,
};
constexpr int EG_QUEEN[64] = {
     -9,  22,  22,  27,  27,  19,  10,  20,
    -17,  20,  32,  41,  58,  25,  30,   0,
    -20,   6,   9,  49,  47,  35,  19,   9,
      3,  22,  24,  45,  57,  40,  57,  36,
    -18,  28,  19,  47,  31,  34,  39,  23,
    -16, -27,  15,   6,   9,  17,  10,   5,
    -22, -23, -30, -16, -16, -23, -36, -32,
    -33, -28, -22, -43,  -5, -32, -20, -41,
};
constexpr int MG_KING[64] = {
    -65,  23,  16, -15, -56, -34,   2,  13,
     29,  -1, -20,  -7,  -8,  -4, -38, -29,
     -9,  24,   2, -16, -20,   6,  22, -22,
    -17, -20, -12, -27, -30, -25, -14, -36,
    -49,  -1, -27, -39, -46, -44, -33, -51,
    -14, -14, -22, -46, -44, -30, -15, -27,
      1,   7,  -8, -64, -43, -16,   9,   8,
    -15,  36,  12, -54,   8, -28,  24,  14,
};
constexpr int EG_KING[64] = {
    -74, -35, -18, -18, -11,  15,   4, -17,
    -12,  17,  14,  17,  17,  38,  23,  11,
     10,  17,  23,  15,  20,  45,  44,  13,
     -8,  22,  24,  27,  26,  33,  26,   3,
    -18,  -4,  21,  24,  27,  23,   9, -11,
    -19,  -3,  11,  21,  23,  16,   7,  -9,
    -27, -11,   4,  13,  14,   4,  -5, -17,
    -53, -34, -21, -11, -28, -14, -24, -43,
};

struct PstTables {
    int mg[13][64]{};
    int eg[13][64]{};

    PstTables() {
        const int *mgSrc[7] = {nullptr, MG_PAWN, MG_KNIGHT, MG_BISHOP, MG_ROOK, MG_QUEEN, MG_KING};
        const int *egSrc[7] = {nullptr, EG_PAWN, EG_KNIGHT, EG_BISHOP, EG_ROOK, EG_QUEEN, EG_KING};
        for (int tc = 1; tc <= 6; ++tc) {
            for (int sq = 0; sq < 64; ++sq) {
                const int wIdx = sq ^ 56;
                const int bIdx = sq;
                mg[tc][sq] = MG_VAL[tc] + mgSrc[tc][wIdx];
                eg[tc][sq] = EG_VAL[tc] + egSrc[tc][wIdx];
                mg[tc + 6][sq] = MG_VAL[tc] + mgSrc[tc][bIdx];
                eg[tc + 6][sq] = EG_VAL[tc] + egSrc[tc][bIdx];
            }
        }
    }
};

const PstTables &pst() {
    static const PstTables t;
    return t;
}

int64_t monotonicMs() {
    using namespace std::chrono;
    return duration_cast<milliseconds>(steady_clock::now().time_since_epoch()).count();
}

char promoChar(PieceType p) {
    switch (p) {
    case PieceType::Queen:  return 'q';
    case PieceType::Rook:   return 'r';
    case PieceType::Bishop: return 'b';
    case PieceType::Knight: return 'n';
    default:                return '\0';
    }
}

char pieceLetterUpper(PieceType p) {
    switch (p) {
    case PieceType::Knight: return 'N';
    case PieceType::Bishop: return 'B';
    case PieceType::Rook:   return 'R';
    case PieceType::Queen:  return 'Q';
    case PieceType::King:   return 'K';
    default:                return '\0';
    }
}

char pieceFenChar(uint8_t code) {
    static constexpr char MAP[13] = {'.', 'P', 'N', 'B', 'R', 'Q', 'K', 'p', 'n', 'b', 'r', 'q', 'k'};
    return code <= 12 ? MAP[code] : '.';
}

uint8_t fenCharToCode(char c) {
    switch (c) {
    case 'P': return 1;  case 'N': return 2;  case 'B': return 3;
    case 'R': return 4;  case 'Q': return 5;  case 'K': return 6;
    case 'p': return 7;  case 'n': return 8;  case 'b': return 9;
    case 'r': return 10; case 'q': return 11; case 'k': return 12;
    default:  return 0;
    }
}

} // namespace

std::string sqName(int sq) {
    if (sq < 0 || sq >= 64) return "-";
    std::string s(2, ' ');
    s[0] = static_cast<char>('a' + fileOf(sq));
    s[1] = static_cast<char>('1' + rankOf(sq));
    return s;
}

int parseSq(const std::string &name) {
    if (name.size() != 2) return SQ_NONE;
    int f = name[0] - 'a';
    int r = name[1] - '1';
    return sqValid(f, r) ? sqOf(f, r) : SQ_NONE;
}

std::string ChessMove::uci() const {
    if (!isValid()) return "";
    std::string out = sqName(from) + sqName(to);
    if (char p = promoChar(promotion); p != '\0') out.push_back(p);
    return out;
}

Piece BoardState::pieceAt(int sq) const {
    if (sq < 0 || sq >= 64) return {};
    uint8_t c = squares[sq];
    if (c == 0) return {};
    return {decodeSide(c), decodeType(c)};
}

int BoardState::findKing(Side s) const {
    uint8_t target = encodePiece(s, PieceType::King);
    for (int sq = 0; sq < 64; ++sq) {
        if (squares[sq] == target) return sq;
    }
    return SQ_NONE;
}

void BoardState::computeHash() {
    const auto &z = zobrist();
    uint64_t h = 0;
    for (int sq = 0; sq < 64; ++sq) {
        if (squares[sq] != 0) h ^= z.piece[squares[sq]][sq];
    }
    h ^= z.castling[castlingRights & 15];
    if (enPassantSquare != SQ_NONE) h ^= z.epFile[fileOf(enPassantSquare)];
    if (turn == Side::Black) h ^= z.sideToMove;
    zobristHash = h;
}

BoardState BoardState::initial() {
    return *fromFen(INITIAL_FEN);
}

BoardState BoardState::reti1921Study() {
    return *fromFen(RETI_1921_STUDY_FEN);
}

std::optional<BoardState> BoardState::fromFen(const std::string &fen) {
    std::istringstream iss(fen);
    std::string placement, active, castling, ep;
    int half = 0, full = 1;
    if (!(iss >> placement >> active)) return std::nullopt;
    iss >> castling >> ep >> half >> full;

    BoardState st;
    st.squares.fill(0);
    int rank = 7, file = 0;
    for (char c : placement) {
        if (c == '/') {
            if (file != 8) return std::nullopt;
            --rank;
            file = 0;
            if (rank < 0) return std::nullopt;
        } else if (c >= '1' && c <= '8') {
            file += (c - '0');
            if (file > 8) return std::nullopt;
        } else {
            uint8_t code = fenCharToCode(c);
            if (code == 0 || file >= 8) return std::nullopt;
            st.squares[sqOf(file, rank)] = code;
            ++file;
        }
    }
    if (rank != 0 || file != 8) return std::nullopt;
    st.turn = (active == "b") ? Side::Black : Side::White;
    st.castlingRights = 0;
    if (castling != "-") {
        for (char c : castling) {
            if (c == 'K') st.castlingRights |= CASTLE_WK;
            else if (c == 'Q') st.castlingRights |= CASTLE_WQ;
            else if (c == 'k') st.castlingRights |= CASTLE_BK;
            else if (c == 'q') st.castlingRights |= CASTLE_BQ;
        }
    }
    st.enPassantSquare = (ep.size() == 2) ? parseSq(ep) : SQ_NONE;
    st.halfMoveClock = std::max(0, half);
    st.fullMoveNumber = std::max(1, full);
    st.computeHash();
    return st;
}

std::string BoardState::toFen() const {
    std::string out;
    for (int r = 7; r >= 0; --r) {
        int empty = 0;
        for (int f = 0; f < 8; ++f) {
            uint8_t c = squares[sqOf(f, r)];
            if (c == 0) {
                ++empty;
            } else {
                if (empty > 0) {
                    out.push_back(static_cast<char>('0' + empty));
                    empty = 0;
                }
                out.push_back(pieceFenChar(c));
            }
        }
        if (empty > 0) out.push_back(static_cast<char>('0' + empty));
        if (r > 0) out.push_back('/');
    }
    out += (turn == Side::White) ? " w " : " b ";
    if (castlingRights == 0) {
        out += '-';
    } else {
        if (castlingRights & CASTLE_WK) out += 'K';
        if (castlingRights & CASTLE_WQ) out += 'Q';
        if (castlingRights & CASTLE_BK) out += 'k';
        if (castlingRights & CASTLE_BQ) out += 'q';
    }
    out += ' ';
    out += (enPassantSquare != SQ_NONE) ? sqName(enPassantSquare) : "-";
    out += ' ' + std::to_string(halfMoveClock) + ' ' + std::to_string(fullMoveNumber);
    return out;
}

std::string outcomeTitle(GameOutcome o) {
    switch (o) {
    case GameOutcome::WhiteWinsCheckmate:
    case GameOutcome::WhiteWinsTime:
    case GameOutcome::WhiteWinsResignation: return "White wins";
    case GameOutcome::BlackWinsCheckmate:
    case GameOutcome::BlackWinsTime:
    case GameOutcome::BlackWinsResignation: return "Black wins";
    case GameOutcome::DrawStalemate:
    case GameOutcome::DrawRepetition:
    case GameOutcome::DrawFiftyMove:
    case GameOutcome::DrawInsufficientMaterial: return "Draw";
    default: return "";
    }
}

std::string outcomeSubtitle(GameOutcome o) {
    switch (o) {
    case GameOutcome::WhiteWinsCheckmate:
    case GameOutcome::BlackWinsCheckmate:       return "By checkmate";
    case GameOutcome::WhiteWinsTime:
    case GameOutcome::BlackWinsTime:            return "On time";
    case GameOutcome::WhiteWinsResignation:
    case GameOutcome::BlackWinsResignation:     return "By resignation";
    case GameOutcome::DrawStalemate:            return "Stalemate";
    case GameOutcome::DrawRepetition:           return "Threefold repetition";
    case GameOutcome::DrawFiftyMove:            return "Fifty-move rule";
    case GameOutcome::DrawInsufficientMaterial: return "Insufficient material";
    default: return "";
    }
}

std::string outcomePgnResult(GameOutcome o) {
    switch (o) {
    case GameOutcome::WhiteWinsCheckmate:
    case GameOutcome::WhiteWinsTime:
    case GameOutcome::WhiteWinsResignation: return "1-0";
    case GameOutcome::BlackWinsCheckmate:
    case GameOutcome::BlackWinsTime:
    case GameOutcome::BlackWinsResignation: return "0-1";
    case GameOutcome::DrawStalemate:
    case GameOutcome::DrawRepetition:
    case GameOutcome::DrawFiftyMove:
    case GameOutcome::DrawInsufficientMaterial: return "1/2-1/2";
    default: return "*";
    }
}

std::string difficultyId(Difficulty d) {
    switch (d) {
    case Difficulty::Sprout: return "sprout";
    case Difficulty::Casual: return "casual";
    case Difficulty::Club:   return "club";
    case Difficulty::Strong: return "strong";
    case Difficulty::Master: return "master";
    }
    return "casual";
}

std::string difficultyLabel(Difficulty d) {
    switch (d) {
    case Difficulty::Sprout: return "Sprout";
    case Difficulty::Casual: return "Casual";
    case Difficulty::Club:   return "Club";
    case Difficulty::Strong: return "Strong";
    case Difficulty::Master: return "Master";
    }
    return "Casual";
}

int difficultyTargetElo(Difficulty d) {
    switch (d) {
    case Difficulty::Sprout: return 600;
    case Difficulty::Casual: return 1000;
    case Difficulty::Club:   return 1400;
    case Difficulty::Strong: return 1800;
    case Difficulty::Master: return 2200;
    }
    return 1000;
}

Difficulty difficultyFromId(const std::string &id) {
    if (id == "sprout") return Difficulty::Sprout;
    if (id == "club")   return Difficulty::Club;
    if (id == "strong") return Difficulty::Strong;
    if (id == "master") return Difficulty::Master;
    return Difficulty::Casual;
}

std::string gameModeId(GameMode m) {
    switch (m) {
    case GameMode::VsComputer:  return "vs_computer";
    case GameMode::PassAndPlay: return "pass_and_play";
    case GameMode::Tabletop:    return "tabletop";
    }
    return "vs_computer";
}

GameMode gameModeFromId(const std::string &id) {
    if (id == "pass_and_play") return GameMode::PassAndPlay;
    if (id == "tabletop")      return GameMode::Tabletop;
    return GameMode::VsComputer;
}

std::string clockPresetId(ClockPreset p) {
    switch (p) {
    case ClockPreset::Untimed:    return "untimed";
    case ClockPreset::Blitz3_2:   return "3+2";
    case ClockPreset::Blitz5_0:   return "5+0";
    case ClockPreset::Rapid10_0:  return "10+0";
    case ClockPreset::Rapid15_10: return "15+10";
    }
    return "untimed";
}

std::string clockPresetLabel(ClockPreset p) {
    switch (p) {
    case ClockPreset::Untimed:    return "Untimed";
    case ClockPreset::Blitz3_2:   return "3+2";
    case ClockPreset::Blitz5_0:   return "5+0";
    case ClockPreset::Rapid10_0:  return "10+0";
    case ClockPreset::Rapid15_10: return "15+10";
    }
    return "Untimed";
}

int64_t clockInitialMs(ClockPreset p) {
    switch (p) {
    case ClockPreset::Untimed:    return 0;
    case ClockPreset::Blitz3_2:   return 3 * 60 * 1000;
    case ClockPreset::Blitz5_0:   return 5 * 60 * 1000;
    case ClockPreset::Rapid10_0:  return 10 * 60 * 1000;
    case ClockPreset::Rapid15_10: return 15 * 60 * 1000;
    }
    return 0;
}

int64_t clockIncrementMs(ClockPreset p) {
    switch (p) {
    case ClockPreset::Blitz3_2:   return 2000;
    case ClockPreset::Rapid15_10: return 10000;
    default:                      return 0;
    }
}

ClockPreset clockPresetFromId(const std::string &id) {
    if (id == "3+2")   return ClockPreset::Blitz3_2;
    if (id == "5+0")   return ClockPreset::Blitz5_0;
    if (id == "10+0")  return ClockPreset::Rapid10_0;
    if (id == "15+10") return ClockPreset::Rapid15_10;
    return ClockPreset::Untimed;
}

std::string formatClockMs(int64_t ms) {
    int64_t clamped = std::max<int64_t>(0, ms);
    int64_t totalSec = clamped / 1000;
    int64_t mins = totalSec / 60;
    int64_t secs = totalSec % 60;
    char buf[24];
    if (clamped < 20000) {
        int64_t tenths = (clamped % 1000) / 100;
        std::snprintf(buf, sizeof(buf), "%lld:%02lld.%lld",
                      static_cast<long long>(mins), static_cast<long long>(secs),
                      static_cast<long long>(tenths));
    } else {
        std::snprintf(buf, sizeof(buf), "%lld:%02lld",
                      static_cast<long long>(mins), static_cast<long long>(secs));
    }
    return buf;
}

// -----------------------------------------------------------------------------
// MoveGen
// -----------------------------------------------------------------------------

namespace MoveGen {

bool isSquareAttacked(const std::array<uint8_t, 64> &squares, int sq, Side bySide) {
    const int f = fileOf(sq);
    const int r = rankOf(sq);

    // Pawn attacks
    const int pawnRank = r + (bySide == Side::White ? -1 : 1);
    const uint8_t atkPawn = encodePiece(bySide, PieceType::Pawn);
    if (pawnRank >= 0 && pawnRank < 8) {
        if (f > 0 && squares[sqOf(f - 1, pawnRank)] == atkPawn) return true;
        if (f < 7 && squares[sqOf(f + 1, pawnRank)] == atkPawn) return true;
    }

    // Knight attacks
    const uint8_t atkKnight = encodePiece(bySide, PieceType::Knight);
    for (const auto &d : KNIGHT_D) {
        int nf = f + d[0], nr = r + d[1];
        if (sqValid(nf, nr) && squares[sqOf(nf, nr)] == atkKnight) return true;
    }

    // King attacks
    const uint8_t atkKing = encodePiece(bySide, PieceType::King);
    for (const auto &d : KING_D) {
        int nf = f + d[0], nr = r + d[1];
        if (sqValid(nf, nr) && squares[sqOf(nf, nr)] == atkKing) return true;
    }

    // Diagonal sliders (Bishop / Queen)
    const uint8_t atkBishop = encodePiece(bySide, PieceType::Bishop);
    const uint8_t atkQueen = encodePiece(bySide, PieceType::Queen);
    for (const auto &d : BISHOP_D) {
        int cf = f + d[0], cr = r + d[1];
        while (sqValid(cf, cr)) {
            uint8_t c = squares[sqOf(cf, cr)];
            if (c != 0) {
                if (c == atkBishop || c == atkQueen) return true;
                break;
            }
            cf += d[0];
            cr += d[1];
        }
    }

    // Orthogonal sliders (Rook / Queen)
    const uint8_t atkRook = encodePiece(bySide, PieceType::Rook);
    for (const auto &d : ROOK_D) {
        int cf = f + d[0], cr = r + d[1];
        while (sqValid(cf, cr)) {
            uint8_t c = squares[sqOf(cf, cr)];
            if (c != 0) {
                if (c == atkRook || c == atkQueen) return true;
                break;
            }
            cf += d[0];
            cr += d[1];
        }
    }
    return false;
}

bool isInCheck(const BoardState &state, Side side) {
    int ksq = state.findKing(side);
    if (ksq == SQ_NONE) return false;
    return isSquareAttacked(state.squares, ksq, opposite(side));
}

BoardState applyMove(const BoardState &state, const ChessMove &move) {
    BoardState next = state;
    const uint8_t movingCode = state.squares[move.from];
    const PieceType movingType = decodeType(movingCode);
    const Side mover = state.turn;

    next.squares[move.from] = 0;
    next.squares[move.to] = (move.promotion != PieceType::None)
                                ? encodePiece(mover, move.promotion)
                                : movingCode;

    if (move.isEnPassant) {
        int capSq = sqOf(fileOf(move.to), rankOf(move.from));
        next.squares[capSq] = 0;
    }
    if (move.isCastleKingSide) {
        int rFrom = (mover == Side::White) ? SQ_H1 : SQ_H8;
        int rTo   = (mover == Side::White) ? SQ_F1 : SQ_F8;
        next.squares[rTo] = next.squares[rFrom];
        next.squares[rFrom] = 0;
    } else if (move.isCastleQueenSide) {
        int rFrom = (mover == Side::White) ? SQ_A1 : SQ_A8;
        int rTo   = (mover == Side::White) ? SQ_D1 : SQ_D8;
        next.squares[rTo] = next.squares[rFrom];
        next.squares[rFrom] = 0;
    }

    // Castling rights updates
    uint8_t cr = state.castlingRights;
    if (move.from == SQ_E1 || move.to == SQ_E1) cr &= ~(CASTLE_WK | CASTLE_WQ);
    if (move.from == SQ_H1 || move.to == SQ_H1) cr &= ~CASTLE_WK;
    if (move.from == SQ_A1 || move.to == SQ_A1) cr &= ~CASTLE_WQ;
    if (move.from == SQ_E8 || move.to == SQ_E8) cr &= ~(CASTLE_BK | CASTLE_BQ);
    if (move.from == SQ_H8 || move.to == SQ_H8) cr &= ~CASTLE_BK;
    if (move.from == SQ_A8 || move.to == SQ_A8) cr &= ~CASTLE_BQ;
    next.castlingRights = cr;

    // En passant target
    next.enPassantSquare = SQ_NONE;
    if (movingType == PieceType::Pawn && std::abs(rankOf(move.to) - rankOf(move.from)) == 2) {
        next.enPassantSquare = sqOf(fileOf(move.from), (rankOf(move.from) + rankOf(move.to)) / 2);
    }

    next.halfMoveClock = (movingType == PieceType::Pawn || move.isCapture()) ? 0 : (state.halfMoveClock + 1);
    next.fullMoveNumber = (mover == Side::Black) ? (state.fullMoveNumber + 1) : state.fullMoveNumber;
    next.turn = opposite(mover);
    next.computeHash();
    return next;
}

std::vector<ChessMove> legalMoves(const BoardState &state, bool capturesOnly) {
    std::vector<ChessMove> pseudo;
    pseudo.reserve(48);

    const Side us = state.turn;
    const Side them = opposite(us);
    const int pawnDir = (us == Side::White) ? 1 : -1;
    const int startRank = (us == Side::White) ? 1 : 6;
    const int promoRank = (us == Side::White) ? 7 : 0;

    auto addPawnMoves = [&](int from, int to, PieceType cap, bool isEp) {
        if (rankOf(to) == promoRank) {
            for (PieceType p : {PieceType::Queen, PieceType::Rook, PieceType::Bishop, PieceType::Knight}) {
                ChessMove m;
                m.from = from; m.to = to; m.promotion = p; m.captured = cap; m.isEnPassant = isEp;
                pseudo.push_back(m);
            }
        } else {
            ChessMove m;
            m.from = from; m.to = to; m.captured = cap; m.isEnPassant = isEp;
            pseudo.push_back(m);
        }
    };

    for (int sq = 0; sq < 64; ++sq) {
        uint8_t code = state.squares[sq];
        if (code == 0 || decodeSide(code) != us) continue;
        PieceType pt = decodeType(code);
        int f = fileOf(sq), r = rankOf(sq);

        switch (pt) {
        case PieceType::Pawn: {
            int nr = r + pawnDir;
            if (nr >= 0 && nr < 8) {
                int oneStep = sqOf(f, nr);
                if (state.squares[oneStep] == 0) {
                    if (!capturesOnly || nr == promoRank) {
                        addPawnMoves(sq, oneStep, PieceType::None, false);
                    }
                    if (!capturesOnly && r == startRank) {
                        int twoStep = sqOf(f, r + 2 * pawnDir);
                        if (state.squares[twoStep] == 0) {
                            ChessMove m; m.from = sq; m.to = twoStep;
                            pseudo.push_back(m);
                        }
                    }
                }
                for (int df : {-1, 1}) {
                    int nf = f + df;
                    if (!sqValid(nf, nr)) continue;
                    int capSq = sqOf(nf, nr);
                    uint8_t target = state.squares[capSq];
                    if (target != 0 && decodeSide(target) == them) {
                        addPawnMoves(sq, capSq, decodeType(target), false);
                    } else if (capSq == state.enPassantSquare) {
                        addPawnMoves(sq, capSq, PieceType::Pawn, true);
                    }
                }
            }
            break;
        }
        case PieceType::Knight: {
            for (const auto &d : KNIGHT_D) {
                int nf = f + d[0], nr = r + d[1];
                if (!sqValid(nf, nr)) continue;
                int t = sqOf(nf, nr);
                uint8_t tc = state.squares[t];
                if (tc == 0) {
                    if (!capturesOnly) { ChessMove m; m.from = sq; m.to = t; pseudo.push_back(m); }
                } else if (decodeSide(tc) == them) {
                    ChessMove m; m.from = sq; m.to = t; m.captured = decodeType(tc); pseudo.push_back(m);
                }
            }
            break;
        }
        case PieceType::Bishop:
        case PieceType::Rook:
        case PieceType::Queen: {
            auto slide = [&](const int dirs[][2], int count) {
                for (int i = 0; i < count; ++i) {
                    int cf = f + dirs[i][0], cr = r + dirs[i][1];
                    while (sqValid(cf, cr)) {
                        int t = sqOf(cf, cr);
                        uint8_t tc = state.squares[t];
                        if (tc == 0) {
                            if (!capturesOnly) { ChessMove m; m.from = sq; m.to = t; pseudo.push_back(m); }
                        } else {
                            if (decodeSide(tc) == them) {
                                ChessMove m; m.from = sq; m.to = t; m.captured = decodeType(tc); pseudo.push_back(m);
                            }
                            break;
                        }
                        cf += dirs[i][0];
                        cr += dirs[i][1];
                    }
                }
            };
            if (pt == PieceType::Bishop || pt == PieceType::Queen) slide(BISHOP_D, 4);
            if (pt == PieceType::Rook   || pt == PieceType::Queen) slide(ROOK_D, 4);
            break;
        }
        case PieceType::King: {
            for (const auto &d : KING_D) {
                int nf = f + d[0], nr = r + d[1];
                if (!sqValid(nf, nr)) continue;
                int t = sqOf(nf, nr);
                uint8_t tc = state.squares[t];
                if (tc == 0) {
                    if (!capturesOnly) { ChessMove m; m.from = sq; m.to = t; pseudo.push_back(m); }
                } else if (decodeSide(tc) == them) {
                    ChessMove m; m.from = sq; m.to = t; m.captured = decodeType(tc); pseudo.push_back(m);
                }
            }
            if (!capturesOnly) {
                if (us == Side::White && sq == SQ_E1) {
                    if ((state.castlingRights & CASTLE_WK) &&
                        state.squares[SQ_F1] == 0 && state.squares[SQ_G1] == 0 &&
                        state.squares[SQ_H1] == encodePiece(Side::White, PieceType::Rook) &&
                        !isSquareAttacked(state.squares, SQ_E1, them) &&
                        !isSquareAttacked(state.squares, SQ_F1, them) &&
                        !isSquareAttacked(state.squares, SQ_G1, them)) {
                        ChessMove m; m.from = SQ_E1; m.to = SQ_G1; m.isCastleKingSide = true;
                        pseudo.push_back(m);
                    }
                    if ((state.castlingRights & CASTLE_WQ) &&
                        state.squares[SQ_D1] == 0 && state.squares[SQ_C1] == 0 && state.squares[SQ_B1] == 0 &&
                        state.squares[SQ_A1] == encodePiece(Side::White, PieceType::Rook) &&
                        !isSquareAttacked(state.squares, SQ_E1, them) &&
                        !isSquareAttacked(state.squares, SQ_D1, them) &&
                        !isSquareAttacked(state.squares, SQ_C1, them)) {
                        ChessMove m; m.from = SQ_E1; m.to = SQ_C1; m.isCastleQueenSide = true;
                        pseudo.push_back(m);
                    }
                } else if (us == Side::Black && sq == SQ_E8) {
                    if ((state.castlingRights & CASTLE_BK) &&
                        state.squares[SQ_F8] == 0 && state.squares[SQ_G8] == 0 &&
                        state.squares[SQ_H8] == encodePiece(Side::Black, PieceType::Rook) &&
                        !isSquareAttacked(state.squares, SQ_E8, them) &&
                        !isSquareAttacked(state.squares, SQ_F8, them) &&
                        !isSquareAttacked(state.squares, SQ_G8, them)) {
                        ChessMove m; m.from = SQ_E8; m.to = SQ_G8; m.isCastleKingSide = true;
                        pseudo.push_back(m);
                    }
                    if ((state.castlingRights & CASTLE_BQ) &&
                        state.squares[SQ_D8] == 0 && state.squares[SQ_C8] == 0 && state.squares[SQ_B8] == 0 &&
                        state.squares[SQ_A8] == encodePiece(Side::Black, PieceType::Rook) &&
                        !isSquareAttacked(state.squares, SQ_E8, them) &&
                        !isSquareAttacked(state.squares, SQ_D8, them) &&
                        !isSquareAttacked(state.squares, SQ_C8, them)) {
                        ChessMove m; m.from = SQ_E8; m.to = SQ_C8; m.isCastleQueenSide = true;
                        pseudo.push_back(m);
                    }
                }
            }
            break;
        }
        default: break;
        }
    }

    std::vector<ChessMove> legal;
    legal.reserve(pseudo.size());
    for (const auto &m : pseudo) {
        BoardState after = applyMove(state, m);
        if (!isInCheck(after, us)) legal.push_back(m);
    }
    return legal;
}

std::optional<ChessMove> parseUci(const BoardState &state, const std::string &uci) {
    if (uci.size() < 4 || uci.size() > 5) return std::nullopt;
    int from = parseSq(uci.substr(0, 2));
    int to = parseSq(uci.substr(2, 2));
    if (from == SQ_NONE || to == SQ_NONE) return std::nullopt;
    PieceType promo = PieceType::None;
    if (uci.size() == 5) {
        char pc = static_cast<char>(std::tolower(static_cast<unsigned char>(uci[4])));
        if (pc == 'q') promo = PieceType::Queen;
        else if (pc == 'r') promo = PieceType::Rook;
        else if (pc == 'b') promo = PieceType::Bishop;
        else if (pc == 'n') promo = PieceType::Knight;
        else return std::nullopt;
    }
    for (const auto &m : legalMoves(state)) {
        if (m.from == from && m.to == to && m.promotion == promo) return m;
    }
    return std::nullopt;
}

std::string toSan(const BoardState &state, const ChessMove &move,
                  const std::vector<ChessMove> *precomputedLegal) {
    std::string out;
    if (move.isCastleKingSide) {
        out = "O-O";
    } else if (move.isCastleQueenSide) {
        out = "O-O-O";
    } else {
        Piece p = state.pieceAt(move.from);
        if (p.type == PieceType::Pawn) {
            if (move.isCapture()) {
                out.push_back(static_cast<char>('a' + fileOf(move.from)));
                out.push_back('x');
            }
            out += sqName(move.to);
            if (move.promotion != PieceType::None) {
                out.push_back('=');
                out.push_back(pieceLetterUpper(move.promotion));
            }
        } else {
            out.push_back(pieceLetterUpper(p.type));
            std::vector<ChessMove> owned;
            const auto &legal = precomputedLegal ? *precomputedLegal : (owned = legalMoves(state));
            bool needFile = false, needRank = false, anyOther = false;
            for (const auto &other : legal) {
                if (other.from == move.from || other.to != move.to) continue;
                if (state.pieceAt(other.from).type != p.type) continue;
                anyOther = true;
                if (fileOf(other.from) == fileOf(move.from)) needRank = true;
                if (rankOf(other.from) == rankOf(move.from)) needFile = true;
            }
            if (anyOther) {
                if (needFile || !needRank) out.push_back(static_cast<char>('a' + fileOf(move.from)));
                if (needRank) out.push_back(static_cast<char>('1' + rankOf(move.from)));
            }
            if (move.isCapture()) out.push_back('x');
            out += sqName(move.to);
        }
    }
    BoardState after = applyMove(state, move);
    if (isInCheck(after, after.turn)) {
        out.push_back(legalMoves(after).empty() ? '#' : '+');
    }
    return out;
}

AlgebraicMatchResult matchAlgebraic(const BoardState &state, const std::string &rawQuery) {
    AlgebraicMatchResult res;
    std::string q;
    q.reserve(rawQuery.size());
    for (char c : rawQuery) {
        if (!std::isspace(static_cast<unsigned char>(c))) q.push_back(c);
    }
    while (!q.empty() && (q.back() == '+' || q.back() == '#' || q.back() == '!' || q.back() == '?')) {
        q.pop_back();
    }
    if (q.empty()) return res;

    auto toLowerStr = [](std::string s) {
        for (char &c : s) c = static_cast<char>(std::tolower(static_cast<unsigned char>(c)));
        return s;
    };
    auto cleanSan = [](std::string s) {
        while (!s.empty() && (s.back() == '+' || s.back() == '#')) s.pop_back();
        return s;
    };
    auto stripXEq = [](const std::string &s) {
        std::string out;
        out.reserve(s.size());
        for (char c : s) {
            if (c != 'x' && c != 'X' && c != '=') out.push_back(c);
        }
        return out;
    };
    auto normalizeCastle = [&](const std::string &s) {
        const std::string l = toLowerStr(s);
        if (l == "0-0-0" || l == "o-o-o" || l == "ooo" || l == "000") return std::string("O-O-O");
        if (l == "0-0" || l == "o-o" || l == "oo" || l == "00") return std::string("O-O");
        return s;
    };

    const std::string qNorm = normalizeCastle(q);
    const std::string qLow = toLowerStr(qNorm);
    const std::string qNoX = stripXEq(qNorm);
    const std::string qNoXLow = toLowerStr(qNoX);

    const auto legal = legalMoves(state);
    std::vector<AlgebraicCandidate> all;
    all.reserve(legal.size());
    for (const auto &m : legal) {
        all.push_back({m, toSan(state, m, &legal)});
    }

    // 1. Exact matches in strict priority order:
    //    (a) case-sensitive SAN, (b) UCI, (c) case-sensitive SAN ignoring 'x'/'=',
    //    (d) case-insensitive SAN, (e) case-insensitive SAN ignoring 'x'/'='.
    auto tryExact = [&](auto pred) -> std::optional<AlgebraicCandidate> {
        int count = 0;
        std::optional<AlgebraicCandidate> hit;
        for (const auto &c : all) {
            if (pred(c)) {
                ++count;
                hit = c;
            }
        }
        return (count == 1) ? hit : std::nullopt;
    };

    res.exact = tryExact([&](const AlgebraicCandidate &c) { return cleanSan(c.san) == qNorm; });
    if (!res.exact.has_value()) {
        res.exact = tryExact([&](const AlgebraicCandidate &c) { return toLowerStr(c.move.uci()) == qLow; });
    }
    if (!res.exact.has_value()) {
        res.exact = tryExact([&](const AlgebraicCandidate &c) { return stripXEq(cleanSan(c.san)) == qNoX; });
    }
    if (!res.exact.has_value()) {
        res.exact = tryExact([&](const AlgebraicCandidate &c) { return toLowerStr(cleanSan(c.san)) == qLow; });
    }
    if (!res.exact.has_value()) {
        res.exact = tryExact([&](const AlgebraicCandidate &c) { return toLowerStr(stripXEq(cleanSan(c.san))) == qNoXLow; });
    }

    // 2. Prefix candidates (exact match first, then case-sensitive prefix, then case-insensitive / UCI prefix).
    auto addUnique = [&](const AlgebraicCandidate &c) {
        if (res.candidates.size() >= 6) return;
        for (const auto &ex : res.candidates) {
            if (ex.move == c.move) return;
        }
        res.candidates.push_back(c);
    };
    auto startsWith = [](const std::string &s, const std::string &prefix) {
        return s.size() >= prefix.size() && s.compare(0, prefix.size(), prefix) == 0;
    };

    if (res.exact.has_value()) addUnique(*res.exact);
    for (const auto &c : all) {
        const std::string cs = cleanSan(c.san);
        if (startsWith(cs, qNorm) || startsWith(stripXEq(cs), qNoX)) addUnique(c);
    }
    for (const auto &c : all) {
        const std::string csLow = toLowerStr(cleanSan(c.san));
        const std::string uciLow = toLowerStr(c.move.uci());
        if (startsWith(csLow, qLow) || startsWith(stripXEq(csLow), qNoXLow) || startsWith(uciLow, qLow)) {
            addUnique(c);
        }
    }
    return res;
}

} // namespace MoveGen

// -----------------------------------------------------------------------------
// GameRules
// -----------------------------------------------------------------------------

namespace GameRules {

bool isInsufficientMaterial(const BoardState &state) {
    int whiteMinors = 0, blackMinors = 0;
    int whiteBishops = 0, blackBishops = 0;
    int whiteBishopColor = -1, blackBishopColor = -1;

    for (int sq = 0; sq < 64; ++sq) {
        uint8_t c = state.squares[sq];
        if (c == 0) continue;
        PieceType pt = decodeType(c);
        if (pt == PieceType::King) continue;
        if (pt == PieceType::Pawn || pt == PieceType::Rook || pt == PieceType::Queen) return false;
        Side s = decodeSide(c);
        int sqColor = (fileOf(sq) + rankOf(sq)) & 1;
        if (s == Side::White) {
            ++whiteMinors;
            if (pt == PieceType::Bishop) { ++whiteBishops; whiteBishopColor = sqColor; }
        } else {
            ++blackMinors;
            if (pt == PieceType::Bishop) { ++blackBishops; blackBishopColor = sqColor; }
        }
    }
    int total = whiteMinors + blackMinors;
    if (total <= 1) return true;
    if (total == 2 && whiteBishops == 1 && blackBishops == 1 && whiteBishopColor == blackBishopColor)
        return true;
    return false;
}

GameOutcome evaluateOutcome(const BoardState &state, int repetitionCount,
                            const std::vector<ChessMove> *precomputedLegal) {
    std::vector<ChessMove> owned;
    const auto &legal = precomputedLegal ? *precomputedLegal : (owned = MoveGen::legalMoves(state));
    if (legal.empty()) {
        if (MoveGen::isInCheck(state, state.turn)) {
            return state.turn == Side::White ? GameOutcome::BlackWinsCheckmate
                                             : GameOutcome::WhiteWinsCheckmate;
        }
        return GameOutcome::DrawStalemate;
    }
    if (repetitionCount >= 3) return GameOutcome::DrawRepetition;
    if (state.halfMoveClock >= 100) return GameOutcome::DrawFiftyMove;
    if (isInsufficientMaterial(state)) return GameOutcome::DrawInsufficientMaterial;
    return GameOutcome::InProgress;
}

MaterialBalance materialBalance(const BoardState &current, const BoardState &initial) {
    int initCounts[13]{};
    int curCounts[13]{};
    for (int sq = 0; sq < 64; ++sq) {
        if (initial.squares[sq] != 0) ++initCounts[initial.squares[sq]];
        if (current.squares[sq] != 0) ++curCounts[current.squares[sq]];
    }

    MaterialBalance mb;
    const PieceType order[5] = {PieceType::Queen, PieceType::Rook, PieceType::Bishop, PieceType::Knight, PieceType::Pawn};
    for (PieceType pt : order) {
        int bCode = encodePiece(Side::Black, pt);
        int missingBlack = std::max(0, initCounts[bCode] - curCounts[bCode]);
        for (int i = 0; i < missingBlack; ++i) mb.capturedByWhite.push_back(pt);

        int wCode = encodePiece(Side::White, pt);
        int missingWhite = std::max(0, initCounts[wCode] - curCounts[wCode]);
        for (int i = 0; i < missingWhite; ++i) mb.capturedByBlack.push_back(pt);
    }

    int wMat = 0, bMat = 0;
    for (int sq = 0; sq < 64; ++sq) {
        uint8_t c = current.squares[sq];
        if (c == 0) continue;
        int v = pieceValue(decodeType(c));
        if (decodeSide(c) == Side::White) wMat += v;
        else bMat += v;
    }
    mb.whiteLead = std::max(0, wMat - bMat);
    mb.blackLead = std::max(0, bMat - wMat);
    return mb;
}

std::string exportPgn(const std::string &initialFen,
                      const std::vector<std::string> &sanMoves,
                      GameOutcome outcome,
                      const std::string &whiteName,
                      const std::string &blackName,
                      const std::string &openingName) {
    std::ostringstream oss;
    std::string res = outcomePgnResult(outcome);
    oss << "[Event \"Reti Chess\"]\n";
    oss << "[Site \"Omarchy Linux\"]\n";
    oss << "[White \"" << whiteName << "\"]\n";
    oss << "[Black \"" << blackName << "\"]\n";
    oss << "[Result \"" << res << "\"]\n";
    if (!openingName.empty()) oss << "[Opening \"" << openingName << "\"]\n";
    if (initialFen != BoardState::INITIAL_FEN) {
        oss << "[SetUp \"1\"]\n[FEN \"" << initialFen << "\"]\n";
    }
    oss << "\n";
    for (size_t i = 0; i < sanMoves.size(); ++i) {
        if (i % 2 == 0) oss << (i / 2 + 1) << ". ";
        oss << sanMoves[i] << " ";
    }
    oss << res << "\n";
    return oss.str();
}

} // namespace GameRules

// -----------------------------------------------------------------------------
// NativeChessEngine
// -----------------------------------------------------------------------------

NativeChessEngine::NativeChessEngine() : tt_(TT_SIZE) {}

NativeChessEngine::TierConfig NativeChessEngine::configForElo(int elo) {
    int clamped = std::clamp(elo, 600, 2400);
    if (clamped <= 750) {
        return {1, 100, 2, 260.0 - (clamped - 600) * 0.45,
                420 - static_cast<int>((clamped - 600) * 0.65), false};
    }
    if (clamped <= 1150) {
        double t = (clamped - 750) / 400.0;
        return {2, static_cast<int64_t>(140 + t * 80.0), clamped < 950 ? 3 : 4,
                175.0 - t * 90.0, static_cast<int>(290 - t * 130.0), clamped >= 850};
    }
    if (clamped <= 1550) {
        double t = (clamped - 1150) / 400.0;
        return {clamped < 1450 ? 3 : 4, static_cast<int64_t>(240 + t * 140.0), 6,
                75.0 - t * 48.0, static_cast<int>(145 - t * 85.0), true};
    }
    if (clamped <= 1950) {
        double t = (clamped - 1550) / 400.0;
        return {5, static_cast<int64_t>(420 + t * 220.0), 8,
                22.0 - t * 16.0, static_cast<int>(45 - t * 33.0), true};
    }
    return {6, clamped >= 2300 ? 1150 : 950, 10, 0.0, 0, true};
}

NativeChessEngine::TierConfig NativeChessEngine::configFor(Difficulty diff) {
    switch (diff) {
    case Difficulty::Sprout: return {1, 100, 2, 260.0, 420, false};
    case Difficulty::Casual: return {2, 180, 4, 115.0, 220, true};
    case Difficulty::Club:   return {3, 300, 6,  45.0,  95, true};
    case Difficulty::Strong: return {5, 520, 8,  12.0,  22, true};
    case Difficulty::Master: return {6, 950, 10,  0.0,   0, true};
    }
    return {2, 180, 4, 115.0, 220, true};
}

int NativeChessEngine::packMove(const ChessMove &m) {
    return (m.from << 10) | (m.to << 4) | static_cast<int>(m.promotion);
}

bool NativeChessEngine::shouldStop() {
    ++nodes_;
    if ((nodes_ & 2047) == 0) {
        if ((cancelFlag_ && cancelFlag_->load(std::memory_order_relaxed)) || monotonicMs() >= deadlineMs_) {
            aborted_ = true;
        }
    }
    return aborted_;
}

void NativeChessEngine::orderMoves(const BoardState &state, std::vector<ChessMove> &moves,
                                   int ply, int ttPacked) const {
    const int k1 = (ply < 64) ? killer1_[ply] : 0;
    const int k2 = (ply < 64) ? killer2_[ply] : 0;
    auto score = [&](const ChessMove &m) -> int {
        int packed = packMove(m);
        if (packed == ttPacked && ttPacked != 0) return 1000000;
        if (m.promotion == PieceType::Queen) return 900000;
        if (m.isCapture()) {
            int v = pieceValue(m.captured);
            int a = pieceValue(state.pieceAt(m.from).type);
            return 500000 + v * 100 - a;
        }
        if (packed == k1 && k1 != 0) return 200000;
        if (packed == k2 && k2 != 0) return 150000;
        if (m.isCastle()) return 50000;
        return 0;
    };
    std::stable_sort(moves.begin(), moves.end(), [&](const ChessMove &a, const ChessMove &b) {
        return score(a) > score(b);
    });
}

int NativeChessEngine::evaluate(const BoardState &state) const {
    const auto &t = pst();
    int mgW = 0, egW = 0, mgB = 0, egB = 0, phase = 0;
    int wBishops = 0, bBishops = 0;
    int wKing = SQ_E1, bKing = SQ_E8;

    for (int sq = 0; sq < 64; ++sq) {
        uint8_t c = state.squares[sq];
        if (c == 0) continue;
        if (c <= 6) {
            mgW += t.mg[c][sq];
            egW += t.eg[c][sq];
            phase += PHASE_W[c];
            if (c == 3) ++wBishops;
            if (c == 6) wKing = sq;
        } else {
            int tc = c - 6;
            mgB += t.mg[c][sq];
            egB += t.eg[c][sq];
            phase += PHASE_W[tc];
            if (tc == 3) ++bBishops;
            if (tc == 6) bKing = sq;
        }
    }
    if (wBishops >= 2) { mgW += 30; egW += 45; }
    if (bBishops >= 2) { mgB += 30; egB += 45; }

    int mgPhase = std::min(phase, 24);
    int egPhase = 24 - mgPhase;
    int score = ((mgW - mgB) * mgPhase + (egW - egB) * egPhase) / 24;

    if (egPhase >= 18 && std::abs(score) >= 280) {
        int winK = (score > 0) ? wKing : bKing;
        int loseK = (score > 0) ? bKing : wKing;
        int lkf = fileOf(loseK), lkr = rankOf(loseK);
        int centerDist = std::max(3 - lkf, lkf - 4) + std::max(3 - lkr, lkr - 4);
        int kingsDist = std::abs(fileOf(winK) - lkf) + std::abs(rankOf(winK) - lkr);
        int mopUp = centerDist * 14 + (14 - kingsDist) * 6;
        score += (score > 0) ? mopUp : -mopUp;
    }

    return state.turn == Side::White ? score : -score;
}

int NativeChessEngine::quiescence(const BoardState &state, int alpha, int beta, int ply) {
    if (shouldStop()) return 0;
    int standPat = evaluate(state);
    if (ply >= 16) return standPat;
    if (standPat >= beta) return beta;
    if (standPat > alpha) alpha = standPat;

    auto captures = MoveGen::legalMoves(state, true);
    if (captures.empty()) return alpha;
    orderMoves(state, captures, ply, 0);

    for (const auto &m : captures) {
        BoardState child = MoveGen::applyMove(state, m);
        int score = -quiescence(child, -beta, -alpha, ply + 1);
        if (aborted_) return 0;
        if (score >= beta) return beta;
        if (score > alpha) alpha = score;
    }
    return alpha;
}

int NativeChessEngine::negamax(const BoardState &state, int depth, int alpha, int beta, int ply, bool useQ) {
    if (shouldStop()) return 0;
    if (state.halfMoveClock >= 100 || GameRules::isInsufficientMaterial(state)) return 0;

    int ttIdx = static_cast<int>(state.zobristHash) & TT_MASK;
    int ttBest = 0;
    const TTEntry &e = tt_[ttIdx];
    if (e.hash == state.zobristHash) {
        ttBest = e.move;
        if (e.depth >= depth) {
            if (e.flag == 0) return e.score;
            if (e.flag == 1 && e.score >= beta) return e.score;
            if (e.flag == 2 && e.score <= alpha) return e.score;
        }
    }

    bool inCheck = MoveGen::isInCheck(state, state.turn);
    int effDepth = (inCheck && ply < 12) ? depth + 1 : depth;

    if (effDepth <= 0) {
        return useQ ? quiescence(state, alpha, beta, ply) : evaluate(state);
    }

    auto legal = MoveGen::legalMoves(state);
    if (legal.empty()) {
        return inCheck ? (-MATE_SCORE + ply) : 0;
    }

    orderMoves(state, legal, ply, ttBest);
    int bestScore = -INF;
    int bestPacked = 0;
    int origAlpha = alpha;

    for (const auto &m : legal) {
        BoardState child = MoveGen::applyMove(state, m);
        int score = -negamax(child, effDepth - 1, -beta, -alpha, ply + 1, useQ);
        if (aborted_) return 0;
        if (score > bestScore) {
            bestScore = score;
            bestPacked = packMove(m);
            if (score > alpha) {
                alpha = score;
                if (alpha >= beta) {
                    if (!m.isCapture() && ply < 64) {
                        killer2_[ply] = killer1_[ply];
                        killer1_[ply] = bestPacked;
                    }
                    break;
                }
            }
        }
    }

    TTEntry &slot = tt_[ttIdx];
    slot.hash = state.zobristHash;
    slot.depth = static_cast<int8_t>(std::min(effDepth, 120));
    slot.flag = (bestScore <= origAlpha) ? 2 : (bestScore >= beta ? 1 : 0);
    slot.score = bestScore;
    slot.move = bestPacked;
    return bestScore;
}

int NativeChessEngine::evaluateMoveCentipawnLoss(const BoardState &before, const ChessMove &playedMove) {
    auto legal = MoveGen::legalMoves(before);
    if (legal.size() <= 1) return 0;

    nodes_ = 0;
    aborted_ = false;
    cancelFlag_ = nullptr;
    deadlineMs_ = monotonicMs() + 55;
    killer1_.fill(0);
    killer2_.fill(0);

    orderMoves(before, legal, 0, packMove(playedMove));
    int bestScore = -INF;
    int playedScore = -INF;

    for (const auto &m : legal) {
        if (shouldStop()) break;
        BoardState child = MoveGen::applyMove(before, m);
        int score = -negamax(child, 1, -INF, INF, 1, true);
        if (aborted_) break;
        if (score > bestScore) bestScore = score;
        if (m == playedMove) playedScore = score;
    }
    if (playedScore == -INF) {
        aborted_ = false;
        deadlineMs_ = monotonicMs() + 25;
        playedScore = -negamax(MoveGen::applyMove(before, playedMove), 1, -INF, INF, 1, true);
        if (playedScore > bestScore) bestScore = playedScore;
    }
    if (bestScore == -INF) return 0;

    int normBest = std::clamp(bestScore, -1200, 1200);
    int normPlayed = std::clamp(playedScore, -1200, 1200);
    return std::clamp(normBest - normPlayed, 0, 900);
}

std::optional<ChessMove> NativeChessEngine::chooseMove(
    const BoardState &state,
    const std::vector<std::string> &playedUciMoves,
    const std::string &initialFen,
    Difficulty difficulty,
    const std::vector<uint64_t> &positionHistoryHashes,
    int targetEloOverride,
    const std::atomic<bool> *cancelFlag) {
    auto legal = MoveGen::legalMoves(state);
    if (legal.empty()) return std::nullopt;
    if (legal.size() == 1) return legal[0];

    TierConfig cfg = (targetEloOverride > 0) ? configForElo(targetEloOverride) : configFor(difficulty);

    if (static_cast<int>(playedUciMoves.size()) < cfg.maxBookPly && initialFen == BoardState::INITIAL_FEN) {
        if (auto bookUci = OpeningBook::pickBookMove(playedUciMoves, initialFen); bookUci.has_value()) {
            if (auto parsed = MoveGen::parseUci(state, *bookUci); parsed.has_value()) return *parsed;
        }
    }

    nodes_ = 0;
    aborted_ = false;
    cancelFlag_ = cancelFlag;
    deadlineMs_ = monotonicMs() + cfg.timeBudgetMs;
    killer1_.fill(0);
    killer2_.fill(0);

    std::vector<std::pair<ChessMove, int>> scoredRoot;
    ChessMove bestMove = legal[0];

    auto inHistory = [&](uint64_t h) {
        return std::find(positionHistoryHashes.begin(), positionHistoryHashes.end(), h) != positionHistoryHashes.end();
    };

    for (int depth = 1; depth <= cfg.maxDepth; ++depth) {
        if (cancelFlag && cancelFlag->load(std::memory_order_relaxed)) break;
        std::vector<std::pair<ChessMove, int>> depthScores;
        depthScores.reserve(legal.size());
        auto ordered = legal;
        orderMoves(state, ordered, 0, packMove(bestMove));

        int alpha = -INF;
        constexpr int beta = INF;
        bool completed = true;
        ChessMove iterBest = ordered[0];
        int iterBestScore = -INF;

        for (size_t idx = 0; idx < ordered.size(); ++idx) {
            if (shouldStop()) { completed = false; break; }
            const auto &move = ordered[idx];
            BoardState child = MoveGen::applyMove(state, move);
            int score = 0;
            bool failedLow = false;
            if (inHistory(child.zobristHash) && evaluate(state) > 30) {
                score = 0;
            } else if (cfg.softmaxTemp > 0.0) {
                score = -negamax(child, depth - 1, -INF, INF, 1, cfg.useQuiescence);
            } else if (idx == 0) {
                score = -negamax(child, depth - 1, -beta, -alpha, 1, cfg.useQuiescence);
            } else {
                score = -negamax(child, depth - 1, -alpha - 1, -alpha, 1, cfg.useQuiescence);
                if (!aborted_ && score > alpha && score < beta) {
                    score = -negamax(child, depth - 1, -beta, -alpha, 1, cfg.useQuiescence);
                } else if (score <= alpha) {
                    failedLow = true;
                }
            }
            if (aborted_) { completed = false; break; }
            const int recordScore = failedLow ? std::min(score, alpha - 1) : score;
            depthScores.push_back({move, recordScore});
            if (!failedLow && score > iterBestScore) {
                iterBestScore = score;
                iterBest = move;
            }
            if (score > alpha) {
                alpha = score;
                bestMove = move;
            }
        }
        if (completed && !depthScores.empty()) {
            std::stable_sort(depthScores.begin(), depthScores.end(),
                             [](const auto &a, const auto &b) { return a.second > b.second; });
            scoredRoot = std::move(depthScores);
            bestMove = (cfg.softmaxTemp <= 0.0) ? iterBest : scoredRoot[0].first;
            if (iterBestScore > MATE_SCORE - 100) break;
        } else {
            break;
        }
    }

    if (cfg.softmaxTemp <= 0.0 || scoredRoot.size() <= 1) return bestMove;
    int topScore = scoredRoot[0].second;
    int effElo = (targetEloOverride > 0) ? targetEloOverride : difficultyTargetElo(difficulty);
    if (effElo >= 800 && topScore >= MATE_SCORE - 2) return bestMove;

    std::vector<std::pair<ChessMove, int>> candidates;
    for (const auto &p : scoredRoot) {
        if (topScore - p.second <= cfg.maxCandidateGapCp && candidates.size() < 6) {
            candidates.push_back(p);
        }
    }
    if (candidates.size() <= 1) return bestMove;

    std::vector<double> weights(candidates.size());
    double sum = 0.0;
    for (size_t i = 0; i < candidates.size(); ++i) {
        weights[i] = std::exp(static_cast<double>(candidates[i].second - topScore) / cfg.softmaxTemp);
        sum += weights[i];
    }
    static thread_local std::mt19937_64 rng{std::random_device{}()};
    std::uniform_real_distribution<double> dist(0.0, sum);
    double roll = dist(rng);
    for (size_t i = 0; i < candidates.size(); ++i) {
        roll -= weights[i];
        if (roll <= 0.0) return candidates[i].first;
    }
    return candidates[0].first;
}

} // namespace reti
