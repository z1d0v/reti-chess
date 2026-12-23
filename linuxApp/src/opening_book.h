#pragma once

#include <optional>
#include <string>
#include <vector>

namespace reti {

struct OpeningMatch {
    std::string eco;
    std::string name;
    std::string commentary;
    int matchedDepth = 0;
};

namespace OpeningBook {
std::optional<OpeningMatch> identify(const std::vector<std::string> &playedUciMoves,
                                     const std::string &initialFen);
std::optional<std::string> pickBookMove(const std::vector<std::string> &playedUciMoves,
                                        const std::string &initialFen);
} // namespace OpeningBook

} // namespace reti
