#pragma once

#include "chess.h"

#include <optional>
#include <string>
#include <vector>

namespace reti {

namespace MoveCommentator {

std::optional<std::string> initialComment(const std::string &initialFen, const std::string &studyLabel);

std::string commentOnMove(const BoardState &before,
                          const ChessMove &move,
                          const BoardState &after,
                          const std::string &san,
                          const std::vector<std::string> &playedUciMoves,
                          const std::string &initialFen,
                          GameOutcome outcome,
                          const std::string &studyLabel = "");

std::string explainHint(const BoardState &before,
                        const ChessMove &move,
                        const std::string &san,
                        const std::vector<std::string> &playedUciMoves,
                        const std::string &initialFen);

} // namespace MoveCommentator
} // namespace reti
