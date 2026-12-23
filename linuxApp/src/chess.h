#pragma once

#include <array>
#include <atomic>
#include <cstdint>
#include <optional>
#include <string>
#include <vector>

namespace reti {

enum class Side : uint8_t { White = 0, Black = 1 };

inline constexpr Side opposite(Side s) {
    return s == Side::White ? Side::Black : Side::White;
}

enum class PieceType : uint8_t {
    None = 0,
    Pawn = 1,
    Knight = 2,
    Bishop = 3,
    Rook = 4,
    Queen = 5,
    King = 6,
};

inline constexpr int pieceValue(PieceType t) {
    switch (t) {
    case PieceType::Pawn:   return 1;
    case PieceType::Knight: return 3;
    case PieceType::Bishop: return 3;
    case PieceType::Rook:   return 5;
    case PieceType::Queen:  return 9;
    case PieceType::King:   return 0;
    default:                return 0;
    }
}

struct Piece {
    Side side = Side::White;
    PieceType type = PieceType::None;
    bool isEmpty() const { return type == PieceType::None; }
    bool operator==(const Piece &o) const { return side == o.side && type == o.type; }
    bool operator!=(const Piece &o) const { return !(*this == o); }
};

// Piece codes 0 = empty, 1..6 = White P..K, 7..12 = Black P..K.
inline constexpr uint8_t encodePiece(Side s, PieceType t) {
    if (t == PieceType::None) return 0;
    return static_cast<uint8_t>(t) + (s == Side::Black ? 6 : 0);
}

inline constexpr PieceType decodeType(uint8_t code) {
    if (code == 0 || code > 12) return PieceType::None;
    return static_cast<PieceType>(code <= 6 ? code : code - 6);
}

inline constexpr Side decodeSide(uint8_t code) {
    return code <= 6 ? Side::White : Side::Black;
}

// Square helpers (a1 = 0 .. h8 = 63, -1 = none).
constexpr int SQ_NONE = -1;
constexpr int SQ_A1 = 0, SQ_B1 = 1, SQ_C1 = 2, SQ_D1 = 3, SQ_E1 = 4, SQ_F1 = 5, SQ_G1 = 6, SQ_H1 = 7;
constexpr int SQ_E2 = 12;
constexpr int SQ_A8 = 56, SQ_B8 = 57, SQ_C8 = 58, SQ_D8 = 59, SQ_E8 = 60, SQ_F8 = 61, SQ_G8 = 62, SQ_H8 = 63;

inline constexpr int sqOf(int file, int rank) { return rank * 8 + file; }
inline constexpr int fileOf(int sq) { return sq & 7; }
inline constexpr int rankOf(int sq) { return sq >> 3; }
inline constexpr bool sqValid(int file, int rank) { return file >= 0 && file < 8 && rank >= 0 && rank < 8; }
inline constexpr int mirrorSq(int sq) { return sq ^ 56; }

std::string sqName(int sq);
int parseSq(const std::string &name);

constexpr uint8_t CASTLE_WK = 1;
constexpr uint8_t CASTLE_WQ = 2;
constexpr uint8_t CASTLE_BK = 4;
constexpr uint8_t CASTLE_BQ = 8;

struct ChessMove {
    int from = SQ_NONE;
    int to = SQ_NONE;
    PieceType promotion = PieceType::None;
    PieceType captured = PieceType::None;
    bool isEnPassant = false;
    bool isCastleKingSide = false;
    bool isCastleQueenSide = false;

    bool isCapture() const { return captured != PieceType::None || isEnPassant; }
    bool isCastle() const { return isCastleKingSide || isCastleQueenSide; }
    bool isValid() const { return from >= 0 && from < 64 && to >= 0 && to < 64; }
    std::string uci() const;
    bool operator==(const ChessMove &o) const {
        return from == o.from && to == o.to && promotion == o.promotion;
    }
};

struct BoardState {
    static constexpr const char *INITIAL_FEN =
        "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    static constexpr const char *RETI_1921_STUDY_FEN =
        "7K/8/k1P5/7p/8/8/8/8 w - - 0 1";

    std::array<uint8_t, 64> squares{};
    Side turn = Side::White;
    uint8_t castlingRights = 0;
    int enPassantSquare = SQ_NONE;
    int halfMoveClock = 0;
    int fullMoveNumber = 1;
    uint64_t zobristHash = 0;

    static BoardState initial();
    static BoardState reti1921Study();
    static std::optional<BoardState> fromFen(const std::string &fen);

    std::string toFen() const;
    Piece pieceAt(int sq) const;
    int findKing(Side s) const;
    void computeHash();
};

enum class GameOutcome : uint8_t {
    InProgress,
    WhiteWinsCheckmate,
    BlackWinsCheckmate,
    WhiteWinsTime,
    BlackWinsTime,
    WhiteWinsResignation,
    BlackWinsResignation,
    DrawStalemate,
    DrawRepetition,
    DrawFiftyMove,
    DrawInsufficientMaterial,
};

inline constexpr bool isGameOver(GameOutcome o) { return o != GameOutcome::InProgress; }
inline constexpr bool isCheckmate(GameOutcome o) {
    return o == GameOutcome::WhiteWinsCheckmate || o == GameOutcome::BlackWinsCheckmate;
}
std::string outcomeTitle(GameOutcome o);
std::string outcomeSubtitle(GameOutcome o);
std::string outcomePgnResult(GameOutcome o);

enum class Difficulty : uint8_t { Sprout = 0, Casual, Club, Strong, Master };
std::string difficultyId(Difficulty d);
std::string difficultyLabel(Difficulty d);
int difficultyTargetElo(Difficulty d);
Difficulty difficultyFromId(const std::string &id);

enum class GameMode : uint8_t { VsComputer = 0, PassAndPlay, Tabletop };
std::string gameModeId(GameMode m);
GameMode gameModeFromId(const std::string &id);
inline constexpr bool gameModeAllowsUndo(GameMode m) { return m == GameMode::VsComputer; }

enum class ClockPreset : uint8_t { Untimed = 0, Blitz3_2, Blitz5_0, Rapid10_0, Rapid15_10 };
std::string clockPresetId(ClockPreset p);
std::string clockPresetLabel(ClockPreset p);
int64_t clockInitialMs(ClockPreset p);
int64_t clockIncrementMs(ClockPreset p);
inline constexpr bool clockIsTimed(ClockPreset p) { return p != ClockPreset::Untimed; }
ClockPreset clockPresetFromId(const std::string &id);
std::string formatClockMs(int64_t ms);

struct MaterialBalance {
    std::vector<PieceType> capturedByWhite;
    std::vector<PieceType> capturedByBlack;
    int whiteLead = 0;
    int blackLead = 0;
};

struct AlgebraicCandidate {
    ChessMove move;
    std::string san;
};

struct AlgebraicMatchResult {
    std::optional<AlgebraicCandidate> exact;
    std::vector<AlgebraicCandidate> candidates;
};

namespace MoveGen {
bool isSquareAttacked(const std::array<uint8_t, 64> &squares, int sq, Side bySide);
bool isInCheck(const BoardState &state, Side side);
BoardState applyMove(const BoardState &state, const ChessMove &move);
std::vector<ChessMove> legalMoves(const BoardState &state, bool capturesOnly = false);
std::optional<ChessMove> parseUci(const BoardState &state, const std::string &uci);
std::string toSan(const BoardState &state, const ChessMove &move,
                  const std::vector<ChessMove> *precomputedLegal = nullptr);
AlgebraicMatchResult matchAlgebraic(const BoardState &state, const std::string &query);
} // namespace MoveGen

namespace GameRules {
bool isInsufficientMaterial(const BoardState &state);
GameOutcome evaluateOutcome(const BoardState &state, int repetitionCount = 1,
                            const std::vector<ChessMove> *precomputedLegal = nullptr);
MaterialBalance materialBalance(const BoardState &current, const BoardState &initial);
std::string exportPgn(const std::string &initialFen,
                      const std::vector<std::string> &sanMoves,
                      GameOutcome outcome,
                      const std::string &whiteName,
                      const std::string &blackName,
                      const std::string &openingName = "");
} // namespace GameRules

// Fast native C++17 iterative-deepening Negamax engine with Alpha-Beta, Quiescence,
// Transposition Table, Killer ordering, and tapered PeSTO evaluation.
class NativeChessEngine {
public:
    NativeChessEngine();

    int evaluate(const BoardState &state) const;

    // Fast depth-2 alpha-beta + quiescence probe (~10-25 ms) for offline Ascent accuracy scoring.
    int evaluateMoveCentipawnLoss(const BoardState &before, const ChessMove &playedMove);

    std::optional<ChessMove> chooseMove(const BoardState &state,
                                        const std::vector<std::string> &playedUciMoves,
                                        const std::string &initialFen,
                                        Difficulty difficulty,
                                        const std::vector<uint64_t> &positionHistoryHashes = {},
                                        int targetEloOverride = 0,
                                        const std::atomic<bool> *cancelFlag = nullptr);

private:
    static constexpr int INF = 100000;
    static constexpr int MATE_SCORE = 90000;
    static constexpr int TT_SIZE = 1 << 16;
    static constexpr int TT_MASK = TT_SIZE - 1;

    struct TTEntry {
        uint64_t hash = 0;
        int32_t score = 0;
        int32_t move = 0;
        int8_t depth = 0;
        uint8_t flag = 0;
    };

    struct TierConfig {
        int maxDepth = 3;
        int64_t timeBudgetMs = 300;
        int maxBookPly = 6;
        double softmaxTemp = 0.0;
        int maxCandidateGapCp = 0;
        bool useQuiescence = true;
    };

    static TierConfig configForElo(int elo);
    static TierConfig configFor(Difficulty diff);

    int negamax(const BoardState &state, int depth, int alpha, int beta, int ply, bool useQuiescence);
    int quiescence(const BoardState &state, int alpha, int beta, int ply);
    bool shouldStop();
    void orderMoves(const BoardState &state, std::vector<ChessMove> &moves, int ply, int ttPacked) const;
    static int packMove(const ChessMove &m);

    std::vector<TTEntry> tt_;
    std::array<int, 64> killer1_{};
    std::array<int, 64> killer2_{};
    int nodes_ = 0;
    int64_t deadlineMs_ = 0;
    bool aborted_ = false;
    const std::atomic<bool> *cancelFlag_ = nullptr;
};

} // namespace reti
