#include "ascent.h"

#include <algorithm>
#include <cmath>

namespace reti {

std::string ascentRankLabel(AscentRank r) {
    switch (r) {
    case AscentRank::Novice:      return "Novice";
    case AscentRank::Apprentice:  return "Apprentice";
    case AscentRank::Club:        return "Club";
    case AscentRank::Candidate:   return "Candidate";
    case AscentRank::Master:      return "Master";
    case AscentRank::Grandmaster: return "Grandmaster";
    }
    return "Novice";
}

PieceType ascentRankPiece(AscentRank r) {
    switch (r) {
    case AscentRank::Novice:      return PieceType::Pawn;
    case AscentRank::Apprentice:  return PieceType::Knight;
    case AscentRank::Club:        return PieceType::Bishop;
    case AscentRank::Candidate:   return PieceType::Rook;
    case AscentRank::Master:      return PieceType::Queen;
    case AscentRank::Grandmaster: return PieceType::King;
    }
    return PieceType::Pawn;
}

AscentRank ascentRankForElo(int elo) {
    if (elo >= 2000) return AscentRank::Grandmaster;
    if (elo >= 1700) return AscentRank::Master;
    if (elo >= 1400) return AscentRank::Candidate;
    if (elo >= 1100) return AscentRank::Club;
    if (elo >= 800)  return AscentRank::Apprentice;
    return AscentRank::Novice;
}

int AscentRunState::wins() const {
    int n = 0;
    for (const auto &e : entries) if (e.result == AscentGameResult::Win) ++n;
    return n;
}

int AscentRunState::draws() const {
    int n = 0;
    for (const auto &e : entries) if (e.result == AscentGameResult::Draw) ++n;
    return n;
}

int AscentRunState::losses() const {
    int n = 0;
    for (const auto &e : entries) if (e.result == AscentGameResult::Loss) ++n;
    return n;
}

int AscentRunState::highestBotBeaten() const {
    int best = 0;
    for (const auto &e : entries) {
        if (e.result == AscentGameResult::Win) best = std::max(best, e.opponentElo);
    }
    return best;
}

int AscentRunState::totalMeasuredMoves() const {
    int total = 0;
    for (const auto &e : entries) total += e.measuredMoves;
    return total;
}

int AscentRunState::aggregateAccuracyPercent() const {
    int total = totalMeasuredMoves();
    if (total <= 0) return 0;
    int64_t weighted = 0;
    for (const auto &e : entries) {
        weighted += static_cast<int64_t>(e.accuracyPercent) * e.measuredMoves;
    }
    return std::clamp(static_cast<int>(static_cast<double>(weighted) / total), 0, 100);
}

namespace AscentEngine {

namespace {
int roundToNearest5(double v) {
    return static_cast<int>(std::lround(v / 5.0)) * 5;
}
} // namespace

std::optional<int> resumeFloorFor(const AscentRecord &record) {
    if (record.bestRunElo < 1100) return std::nullopt;
    int stepped = ((record.bestRunElo - 300) / 100) * 100;
    return std::clamp(stepped, 800, 1600);
}

AscentRunState createRun(const std::string &id, int startElo, ClockPreset clock) {
    int clamped = std::clamp(startElo, BASE_START_ELO, 1800);
    AscentRunState run;
    run.id = id;
    run.startElo = clamped;
    run.currentRungElo = clamped;
    run.nextHumanSide = Side::White;
    run.clockPreset = clock;
    return run;
}

double moveAccuracyFromCpLoss(int cpLoss) {
    double c = std::max(0, cpLoss);
    return std::clamp(103.1668 * std::exp(-0.004354 * c) - 3.1669, 0.0, 100.0);
}

std::pair<int, int> computeGameAccuracy(const std::vector<int> &cpLosses) {
    if (cpLosses.empty()) return {0, 0};
    double accSum = 0.0;
    int64_t cpSum = 0;
    for (int loss : cpLosses) {
        int clamped = std::max(0, loss);
        accSum += moveAccuracyFromCpLoss(clamped);
        cpSum += clamped;
    }
    int acc = std::clamp(static_cast<int>(std::lround(accSum / cpLosses.size())), 0, 100);
    int avgCp = std::max(0, static_cast<int>(std::lround(static_cast<double>(cpSum) / cpLosses.size())));
    return {acc, avgCp};
}

int nextRungAfterWin(int currentElo, int moveCount, int accuracyPercent) {
    bool dominant = (accuracyPercent >= 82 || (moveCount >= 1 && moveCount <= 25)) && currentElo < 1800;
    return std::min(currentElo + (dominant ? 200 : 100), MAX_RUNG_ELO);
}

int nextRungAfterDraw(int currentElo) {
    return std::min(currentElo + 50, MAX_RUNG_ELO);
}

int computeRunElo(int startElo, const std::vector<AscentRungEntry> &entries) {
    if (entries.empty()) return startElo;
    int wins = 0, draws = 0;
    double oppSum = 0.0;
    int highestWin = 0, highestDraw = 0, highestOpp = 0;
    for (const auto &e : entries) {
        oppSum += e.opponentElo;
        highestOpp = std::max(highestOpp, e.opponentElo);
        if (e.result == AscentGameResult::Win) {
            ++wins;
            highestWin = std::max(highestWin, e.opponentElo);
        } else if (e.result == AscentGameResult::Draw) {
            ++draws;
            highestDraw = std::max(highestDraw, e.opponentElo);
        }
    }
    if (wins == 0 && draws == 0) {
        return std::max(entries.front().opponentElo - 150, MIN_ELO);
    }

    double avgOpp = oppSum / entries.size();
    double points = wins + draws * 0.5;
    double dampedP = std::clamp((points + 0.5) / (entries.size() + 1.0), 0.05, 0.95);
    double fideDp = -400.0 * std::log10((1.0 - dampedP) / dampedP);
    double perfElo = avgOpp + fideDp;

    int ladderAnchor = (startElo - 150 > MIN_ELO) ? (startElo - 150) : MIN_ELO;
    if (highestWin >= MAX_RUNG_ELO) ladderAnchor = MAX_RUNG_ELO + 100;
    else if (highestDraw >= highestWin && highestDraw > 0) ladderAnchor = highestDraw;
    else if (highestWin > 0) ladderAnchor = highestWin + 50;

    double raw = std::clamp(std::max<double>(ladderAnchor, perfElo),
                            static_cast<double>(MIN_ELO), static_cast<double>(highestOpp + 150));
    return roundToNearest5(raw);
}

int computePlayQualityElo(int runElo, int accuracyPercent, int totalMeasuredMoves) {
    if (totalMeasuredMoves <= 0) return runElo;
    double acc = std::clamp(accuracyPercent, 0, 100);
    double accElo = std::clamp(450.0 + (acc - 35.0) * 28.0, 450.0, 2350.0);
    double ctxElo = runElo + (acc - 75.0) * 12.0;
    double blended = std::clamp(accElo * 0.45 + ctxElo * 0.55, static_cast<double>(MIN_ELO), 2450.0);
    return roundToNearest5(blended);
}

std::pair<AscentRunState, AscentRecord> recordRungOutcome(
    const AscentRunState &run,
    GameOutcome outcome,
    Side humanSide,
    int moveCount,
    const std::vector<int> &humanCpLosses,
    const AscentRecord &previousRecord) {
    if (run.isFinished || !isGameOver(outcome)) return {run, previousRecord};

    AscentGameResult res = AscentGameResult::Draw;
    if (outcome == GameOutcome::WhiteWinsCheckmate ||
        outcome == GameOutcome::WhiteWinsTime ||
        outcome == GameOutcome::WhiteWinsResignation) {
        res = (humanSide == Side::White) ? AscentGameResult::Win : AscentGameResult::Loss;
    } else if (outcome == GameOutcome::BlackWinsCheckmate ||
               outcome == GameOutcome::BlackWinsTime ||
               outcome == GameOutcome::BlackWinsResignation) {
        res = (humanSide == Side::Black) ? AscentGameResult::Win : AscentGameResult::Loss;
    }

    auto [acc, avgCp] = computeGameAccuracy(humanCpLosses);
    std::string sub = outcomeSubtitle(outcome);
    if (sub.rfind("By ", 0) == 0) sub = sub.substr(3);
    if (!sub.empty()) sub[0] = static_cast<char>(std::toupper(static_cast<unsigned char>(sub[0])));

    AscentRungEntry entry;
    entry.rungNumber = static_cast<int>(run.entries.size()) + 1;
    entry.opponentElo = run.currentRungElo;
    entry.humanSide = humanSide;
    entry.result = res;
    entry.moveCount = moveCount;
    entry.accuracyPercent = acc;
    entry.avgCpLoss = avgCp;
    entry.measuredMoves = static_cast<int>(humanCpLosses.size());
    entry.summary = sub;

    AscentRunState next = run;
    next.entries.push_back(entry);

    bool conquered = (res == AscentGameResult::Win && run.currentRungElo >= MAX_RUNG_ELO);
    bool ended = (res == AscentGameResult::Loss || conquered);
    if (!ended) {
        next.currentRungElo = (res == AscentGameResult::Win)
                                  ? nextRungAfterWin(run.currentRungElo, moveCount, acc)
                                  : nextRungAfterDraw(run.currentRungElo);
        next.nextHumanSide = opposite(humanSide);
        return {next, previousRecord};
    }

    int finalRun = computeRunElo(run.startElo, next.entries);
    int finalAcc = next.aggregateAccuracyPercent();
    int finalPlay = computePlayQualityElo(finalRun, finalAcc, next.totalMeasuredMoves());
    bool isNewBest = finalRun > previousRecord.bestRunElo && (next.wins() > 0 || next.draws() > 0);

    next.isFinished = true;
    next.finalRunElo = finalRun;
    next.finalPlayQualityElo = finalPlay;
    next.finalAccuracyPercent = finalAcc;
    next.isNewRecord = isNewBest;

    AscentRecord rec = previousRecord;
    rec.bestRunElo = std::max(rec.bestRunElo, finalRun);
    rec.bestPlayElo = std::max(rec.bestPlayElo, finalPlay);
    rec.bestStreak = std::max(rec.bestStreak, next.streakCount());
    if (next.totalMeasuredMoves() > 0) rec.bestAccuracy = std::max(rec.bestAccuracy, finalAcc);
    rec.highestBotBeaten = std::max(rec.highestBotBeaten, next.highestBotBeaten());
    rec.totalRuns += 1;
    return {next, rec};
}

Difficulty closestDifficulty(int elo) {
    if (elo < 800)  return Difficulty::Sprout;
    if (elo < 1200) return Difficulty::Casual;
    if (elo < 1600) return Difficulty::Club;
    if (elo < 2000) return Difficulty::Strong;
    return Difficulty::Master;
}

} // namespace AscentEngine
} // namespace reti
