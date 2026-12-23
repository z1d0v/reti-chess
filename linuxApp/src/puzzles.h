#pragma once

#include "chess.h"

#include <optional>
#include <set>
#include <string>
#include <vector>

namespace reti {

enum class PuzzleTier : uint8_t { Beginner = 0, Intermediate, Advanced, Study };

std::string puzzleTierId(PuzzleTier t);
std::string puzzleTierLabel(PuzzleTier t);
PuzzleTier puzzleTierFromId(const std::string &id);

struct ChessPuzzle {
    std::string id;
    std::string title;
    PuzzleTier tier;
    std::string theme;
    std::string prompt;
    std::string fen;
    std::vector<std::string> solutionUcis;
    bool expectMate = false;
    std::string solvedNote;

    Side playerSide() const;
};

namespace PuzzleCatalog {
const std::vector<ChessPuzzle> &all();
std::optional<ChessPuzzle> byId(const std::string &id);
ChessPuzzle nextUnsolved(const std::set<std::string> &solvedIds,
                         std::optional<PuzzleTier> tier = std::nullopt,
                         const std::string &afterId = "");
} // namespace PuzzleCatalog

} // namespace reti
