#pragma once

#include "chess.h"

#include <optional>
#include <string>
#include <utility>
#include <vector>

namespace reti {

enum class AscentRank : uint8_t {
    Novice = 0,
    Apprentice,
    Club,
    Candidate,
    Master,
    Grandmaster,
};

std::string ascentRankLabel(AscentRank r);
PieceType ascentRankPiece(AscentRank r);
AscentRank ascentRankForElo(int elo);

enum class AscentGameResult : uint8_t { Win = 0, Draw, Loss };

struct AscentRungEntry {
    int rungNumber = 1;
    int opponentElo = 600;
    Side humanSide = Side::White;
    AscentGameResult result = AscentGameResult::Win;
    int moveCount = 0;
    int accuracyPercent = 0;
    int avgCpLoss = 0;
    int measuredMoves = 0;
    std::string summary;
};

struct AscentRunState {
    std::string id;
    int startElo = 600;
    int currentRungElo = 600;
    Side nextHumanSide = Side::White;
    ClockPreset clockPreset = ClockPreset::Untimed;
    std::vector<AscentRungEntry> entries;
    bool isFinished = false;
    int finalRunElo = 0;
    int finalPlayQualityElo = 0;
    int finalAccuracyPercent = 0;
    bool isNewRecord = false;

    int wins() const;
    int draws() const;
    int losses() const;
    int streakCount() const { return wins() + draws(); }
    int highestBotBeaten() const;
    int totalMeasuredMoves() const;
    int aggregateAccuracyPercent() const;
};

struct AscentRecord {
    int bestRunElo = 0;
    int bestPlayElo = 0;
    int bestStreak = 0;
    int bestAccuracy = 0;
    int highestBotBeaten = 0;
    int totalRuns = 0;

    bool hasRecord() const { return totalRuns > 0 && bestRunElo > 0; }
    AscentRank rank() const { return ascentRankForElo(bestRunElo); }
};

namespace AscentEngine {
constexpr int BASE_START_ELO = 600;
constexpr int MIN_ELO = 400;
constexpr int MAX_RUNG_ELO = 2400;

std::optional<int> resumeFloorFor(const AscentRecord &record);
AscentRunState createRun(const std::string &id, int startElo = BASE_START_ELO,
                         ClockPreset clock = ClockPreset::Untimed);
double moveAccuracyFromCpLoss(int cpLoss);
std::pair<int, int> computeGameAccuracy(const std::vector<int> &cpLosses);
int nextRungAfterWin(int currentElo, int moveCount, int accuracyPercent);
int nextRungAfterDraw(int currentElo);
int computeRunElo(int startElo, const std::vector<AscentRungEntry> &entries);
int computePlayQualityElo(int runElo, int accuracyPercent, int totalMeasuredMoves);
std::pair<AscentRunState, AscentRecord> recordRungOutcome(
    const AscentRunState &run,
    GameOutcome outcome,
    Side humanSide,
    int moveCount,
    const std::vector<int> &humanCpLosses,
    const AscentRecord &previousRecord);
Difficulty closestDifficulty(int elo);
} // namespace AscentEngine

} // namespace reti
